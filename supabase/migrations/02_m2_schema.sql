create extension if not exists pgcrypto;

create table if not exists public.categories (
    id uuid primary key default gen_random_uuid(),
    user_id uuid references auth.users(id) on delete cascade,
    name text not null,
    type text not null check (type in ('INCOME', 'EXPENSE')),
    color text not null default '#2563EB',
    icon text not null default 'default',
    is_default boolean not null default false,
    created_at timestamptz not null default now()
);

create unique index if not exists idx_categories_default_unique
    on public.categories (name, type)
    where user_id is null;

create table if not exists public.transactions (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    wallet_id uuid not null references public.wallets(id) on delete cascade,
    category_id uuid references public.categories(id) on delete restrict,
    type text not null check (type in ('INCOME', 'EXPENSE')),
    amount numeric(15,2) not null check (amount > 0),
    note text not null default '',
    transaction_date timestamptz not null default now(),
    group_expense_id uuid,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create index if not exists idx_transactions_user_date
    on public.transactions (user_id, transaction_date desc);

create index if not exists idx_transactions_wallet
    on public.transactions (wallet_id);

create index if not exists idx_transactions_category
    on public.transactions (category_id);

insert into public.categories (user_id, name, type, color, icon, is_default) values
    (null, 'Ăn uống', 'EXPENSE', '#EA580C', 'food', true),
    (null, 'Nhà trọ', 'EXPENSE', '#DC2626', 'home', true),
    (null, 'Di chuyển', 'EXPENSE', '#2563EB', 'transport', true),
    (null, 'Học tập', 'EXPENSE', '#7C3AED', 'study', true),
    (null, 'Mua sắm', 'EXPENSE', '#DB2777', 'shop', true),
    (null, 'Giải trí', 'EXPENSE', '#0891B2', 'fun', true),
    (null, 'Sức khỏe', 'EXPENSE', '#059669', 'health', true),
    (null, 'Chi khác', 'EXPENSE', '#64748B', 'other', true),
    (null, 'Lương', 'INCOME', '#16A34A', 'salary', true),
    (null, 'Trợ cấp', 'INCOME', '#0D9488', 'allowance', true),
    (null, 'Thưởng', 'INCOME', '#CA8A04', 'bonus', true),
    (null, 'Thu khác', 'INCOME', '#4F46E5', 'other', true)
on conflict do nothing;

alter table public.categories enable row level security;
alter table public.transactions enable row level security;

drop policy if exists "m2_categories_select" on public.categories;
create policy "m2_categories_select" on public.categories
    for select using (user_id is null or user_id = auth.uid());

drop policy if exists "m2_categories_insert" on public.categories;
create policy "m2_categories_insert" on public.categories
    for insert with check (user_id = auth.uid() and is_default = false);

drop policy if exists "m2_categories_update" on public.categories;
create policy "m2_categories_update" on public.categories
    for update using (user_id = auth.uid() and is_default = false)
    with check (user_id = auth.uid() and is_default = false);

drop policy if exists "m2_categories_delete" on public.categories;
create policy "m2_categories_delete" on public.categories
    for delete using (user_id = auth.uid() and is_default = false);

drop policy if exists "m2_transactions_all" on public.transactions;
create policy "m2_transactions_all" on public.transactions
    for all using (user_id = auth.uid())
    with check (user_id = auth.uid());

do $$
begin
    if not exists (
        select 1 from pg_publication_tables
        where pubname = 'supabase_realtime'
          and schemaname = 'public'
          and tablename = 'transactions'
    ) then
        alter publication supabase_realtime add table public.transactions;
    end if;
exception when undefined_object then
    null;
end $$;

create or replace function public.upsert_transaction_with_wallet(
    p_id uuid default null,
    p_wallet_id uuid default null,
    p_category_id uuid default null,
    p_type text default 'EXPENSE',
    p_amount numeric default 0,
    p_note text default '',
    p_transaction_date timestamptz default now()
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_user_id uuid := auth.uid();
    v_old public.transactions%rowtype;
    v_saved public.transactions%rowtype;
begin
    if v_user_id is null then
        raise exception 'Unauthenticated';
    end if;

    if p_type not in ('INCOME', 'EXPENSE') then
        raise exception 'Invalid transaction type';
    end if;

    if p_amount is null or p_amount <= 0 then
        raise exception 'Amount must be greater than zero';
    end if;

    perform 1 from public.wallets
    where id = p_wallet_id and user_id = v_user_id
    for update;

    if not found then
        raise exception 'Wallet not found or access denied';
    end if;

    if p_category_id is not null then
        perform 1 from public.categories
        where id = p_category_id and (user_id is null or user_id = v_user_id);
        if not found then
            raise exception 'Category not found or access denied';
        end if;
    end if;

    if p_id is not null then
        select * into v_old
        from public.transactions
        where id = p_id and user_id = v_user_id
        for update;

        if found then
            perform 1 from public.wallets
            where id = v_old.wallet_id and user_id = v_user_id
            for update;

            if v_old.type = 'INCOME' then
                update public.wallets
                set balance = balance - v_old.amount
                where id = v_old.wallet_id and user_id = v_user_id;
            else
                update public.wallets
                set balance = balance + v_old.amount
                where id = v_old.wallet_id and user_id = v_user_id;
            end if;

            update public.transactions
            set wallet_id = p_wallet_id,
                category_id = p_category_id,
                type = p_type,
                amount = p_amount,
                note = coalesce(p_note, ''),
                transaction_date = coalesce(p_transaction_date, now()),
                updated_at = now()
            where id = p_id and user_id = v_user_id
            returning * into v_saved;
        else
            insert into public.transactions (
                id, user_id, wallet_id, category_id, type, amount, note, transaction_date
            ) values (
                p_id, v_user_id, p_wallet_id, p_category_id, p_type, p_amount,
                coalesce(p_note, ''), coalesce(p_transaction_date, now())
            )
            returning * into v_saved;
        end if;
    else
        insert into public.transactions (
            user_id, wallet_id, category_id, type, amount, note, transaction_date
        ) values (
            v_user_id, p_wallet_id, p_category_id, p_type, p_amount,
            coalesce(p_note, ''), coalesce(p_transaction_date, now())
        )
        returning * into v_saved;
    end if;

    if p_type = 'INCOME' then
        update public.wallets
        set balance = balance + p_amount
        where id = p_wallet_id and user_id = v_user_id;
    else
        update public.wallets
        set balance = balance - p_amount
        where id = p_wallet_id and user_id = v_user_id;
    end if;

    return to_jsonb(v_saved);
end;
$$;

create or replace function public.delete_transaction_with_wallet(
    p_id uuid
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_user_id uuid := auth.uid();
    v_old public.transactions%rowtype;
begin
    if v_user_id is null then
        raise exception 'Unauthenticated';
    end if;

    select * into v_old
    from public.transactions
    where id = p_id and user_id = v_user_id
    for update;

    if not found then
        raise exception 'Transaction not found';
    end if;

    perform 1 from public.wallets
    where id = v_old.wallet_id and user_id = v_user_id
    for update;

    if v_old.type = 'INCOME' then
        update public.wallets
        set balance = balance - v_old.amount
        where id = v_old.wallet_id and user_id = v_user_id;
    else
        update public.wallets
        set balance = balance + v_old.amount
        where id = v_old.wallet_id and user_id = v_user_id;
    end if;

    delete from public.transactions
    where id = p_id and user_id = v_user_id;

    return jsonb_build_object('deleted', true, 'id', p_id);
end;
$$;

create or replace function public.get_dashboard_summary(
    p_start timestamptz default null,
    p_end timestamptz default null
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_user_id uuid := auth.uid();
    v_start timestamptz := coalesce(p_start, date_trunc('month', now()));
    v_end timestamptz := coalesce(p_end, date_trunc('month', now()) + interval '1 month' - interval '1 millisecond');
    v_total_balance numeric(15,2) := 0;
    v_month_income numeric(15,2) := 0;
    v_month_expense numeric(15,2) := 0;
    v_owed_to_me numeric(15,2) := 0;
    v_i_owe numeric(15,2) := 0;
    v_paid_for_others numeric(15,2) := 0;
    v_share_in_others numeric(15,2) := 0;
    v_settled_paid numeric(15,2) := 0;
    v_settled_received numeric(15,2) := 0;
    v_net numeric(15,2) := 0;
begin
    if v_user_id is null then
        raise exception 'Unauthenticated';
    end if;

    select coalesce(sum(balance), 0) into v_total_balance
    from public.wallets
    where user_id = v_user_id;

    select
        coalesce(sum(case when type = 'INCOME' then amount else 0 end), 0),
        coalesce(sum(case when type = 'EXPENSE' then amount else 0 end), 0)
    into v_month_income, v_month_expense
    from public.transactions
    where user_id = v_user_id
      and transaction_date >= v_start
      and transaction_date <= v_end;

    begin
        select coalesce(sum(s.amount), 0) into v_paid_for_others
        from public.group_expenses e
        join public.group_expense_splits s on s.expense_id = e.id
        where e.paid_by = v_user_id and s.user_id <> v_user_id;

        select coalesce(sum(s.amount), 0) into v_share_in_others
        from public.group_expenses e
        join public.group_expense_splits s on s.expense_id = e.id
        where s.user_id = v_user_id and e.paid_by <> v_user_id;

        select coalesce(sum(amount), 0) into v_settled_paid
        from public.settlements
        where from_user = v_user_id;

        select coalesce(sum(amount), 0) into v_settled_received
        from public.settlements
        where to_user = v_user_id;

        v_net := (v_paid_for_others - v_settled_received) - (v_share_in_others - v_settled_paid);
        if v_net >= 0 then
            v_owed_to_me := v_net;
            v_i_owe := 0;
        else
            v_owed_to_me := 0;
            v_i_owe := abs(v_net);
        end if;
    exception when undefined_table or undefined_column then
        v_owed_to_me := 0;
        v_i_owe := 0;
    end;

    return jsonb_build_object(
        'total_balance', v_total_balance,
        'month_income', v_month_income,
        'month_expense', v_month_expense,
        'group_owed_to_me', v_owed_to_me,
        'group_i_owe', v_i_owe,
        'group_net', v_owed_to_me - v_i_owe
    );
end;
$$;

grant execute on function public.upsert_transaction_with_wallet(uuid, uuid, uuid, text, numeric, text, timestamptz) to authenticated;
grant execute on function public.delete_transaction_with_wallet(uuid) to authenticated;
grant execute on function public.get_dashboard_summary(timestamptz, timestamptz) to authenticated;
