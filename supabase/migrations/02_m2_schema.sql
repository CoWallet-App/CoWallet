-- ============================================================================
-- CoWallet - Module 2 Schema (TV2: Danh muc, Giao dich Thu-Chi & Tong quan)
-- Dong bo voi M1 (wallets.balance bigint), M3 (group_expenses/splits/settlements), M4 (Transaction.amount long)
-- Idempotent: an toan chay lai nhieu lan tren Supabase SQL Editor / CLI
-- ============================================================================

create extension if not exists pgcrypto;

-- 1. Bang categories (M2 so huu ghi; M4 doc)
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

create index if not exists idx_categories_user_id
    on public.categories (user_id);

-- 2. Bang transactions (M2 so huu ghi; M4 doc; dung bigint dong bo M1/M3/M4)
create table if not exists public.transactions (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    wallet_id uuid not null references public.wallets(id) on delete cascade,
    category_id uuid references public.categories(id) on delete restrict,
    type text not null check (type in ('INCOME', 'EXPENSE')),
    amount bigint not null check (amount > 0),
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

create index if not exists idx_transactions_group_expense
    on public.transactions (group_expense_id)
    where group_expense_id is not null;

-- 3. Quyen cho role authenticated
grant select, insert, update, delete on public.categories to authenticated;
grant select, insert, update, delete on public.transactions to authenticated;

-- 4. Danh muc mac dinh he thong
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

-- 5. Row Level Security
alter table public.categories enable row level security;
alter table public.transactions enable row level security;

drop policy if exists "m2_categories_select" on public.categories;
create policy "m2_categories_select" on public.categories
    for select to authenticated
    using (user_id is null or user_id = (select auth.uid()));

drop policy if exists "m2_categories_insert" on public.categories;
create policy "m2_categories_insert" on public.categories
    for insert to authenticated
    with check (user_id = (select auth.uid()) and is_default = false);

drop policy if exists "m2_categories_update" on public.categories;
create policy "m2_categories_update" on public.categories
    for update to authenticated
    using (user_id = (select auth.uid()) and is_default = false)
    with check (user_id = (select auth.uid()) and is_default = false);

drop policy if exists "m2_categories_delete" on public.categories;
create policy "m2_categories_delete" on public.categories
    for delete to authenticated
    using (user_id = (select auth.uid()) and is_default = false);

drop policy if exists "m2_transactions_all" on public.transactions;
create policy "m2_transactions_all" on public.transactions
    for all to authenticated
    using (user_id = (select auth.uid()))
    with check (user_id = (select auth.uid()));

-- 6. Bat Realtime cho transactions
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

-- 7. RPC them/sua giao dich va tu dong cap nhat so du vi (atomic)
drop function if exists public.upsert_transaction_with_wallet(uuid, uuid, uuid, text, numeric, text, timestamptz);

create or replace function public.upsert_transaction_with_wallet(
    p_id uuid default null,
    p_wallet_id uuid default null,
    p_category_id uuid default null,
    p_type text default 'EXPENSE',
    p_amount numeric default 0,
    p_note text default '',
    p_transaction_date timestamptz default now(),
    p_group_expense_id uuid default null
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_user_id uuid := auth.uid();
    v_amount bigint := round(coalesce(p_amount, 0))::bigint;
    v_old public.transactions%rowtype;
    v_saved public.transactions%rowtype;
    v_wallet_exists boolean;
begin
    if v_user_id is null then
        raise exception 'Unauthenticated';
    end if;

    if p_type not in ('INCOME', 'EXPENSE') then
        raise exception 'Invalid transaction type';
    end if;

    if p_amount is null or v_amount <= 0 then
        raise exception 'Amount must be greater than zero';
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
            where id in (p_wallet_id, v_old.wallet_id) and user_id = v_user_id
            order by id
            for update;

            select exists(
                select 1 from public.wallets
                where id = p_wallet_id and user_id = v_user_id
            ) into v_wallet_exists;

            if not v_wallet_exists then
                raise exception 'Wallet not found or access denied';
            end if;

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
                amount = v_amount,
                note = coalesce(p_note, ''),
                transaction_date = coalesce(p_transaction_date, now()),
                group_expense_id = coalesce(p_group_expense_id, group_expense_id),
                updated_at = now()
            where id = p_id and user_id = v_user_id
            returning * into v_saved;
        else
            perform 1 from public.wallets
            where id = p_wallet_id and user_id = v_user_id
            for update;

            if not found then
                raise exception 'Wallet not found or access denied';
            end if;

            insert into public.transactions (
                id, user_id, wallet_id, category_id, type, amount, note, transaction_date, group_expense_id
            ) values (
                p_id, v_user_id, p_wallet_id, p_category_id, p_type, v_amount,
                coalesce(p_note, ''), coalesce(p_transaction_date, now()), p_group_expense_id
            )
            returning * into v_saved;
        end if;
    else
        perform 1 from public.wallets
        where id = p_wallet_id and user_id = v_user_id
        for update;

        if not found then
            raise exception 'Wallet not found or access denied';
        end if;

        insert into public.transactions (
            user_id, wallet_id, category_id, type, amount, note, transaction_date, group_expense_id
        ) values (
            v_user_id, p_wallet_id, p_category_id, p_type, v_amount,
            coalesce(p_note, ''), coalesce(p_transaction_date, now()), p_group_expense_id
        )
        returning * into v_saved;
    end if;

    if p_type = 'INCOME' then
        update public.wallets
        set balance = balance + v_amount
        where id = p_wallet_id and user_id = v_user_id;
    else
        update public.wallets
        set balance = balance - v_amount
        where id = p_wallet_id and user_id = v_user_id;
    end if;

    return to_jsonb(v_saved);
end;
$$;

revoke all on function public.upsert_transaction_with_wallet(uuid, uuid, uuid, text, numeric, text, timestamptz, uuid) from public, anon;
grant execute on function public.upsert_transaction_with_wallet(uuid, uuid, uuid, text, numeric, text, timestamptz, uuid) to authenticated;

-- 8. RPC xoa giao dich va hoan tra so du vi (atomic)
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

revoke all on function public.delete_transaction_with_wallet(uuid) from public, anon;
grant execute on function public.delete_transaction_with_wallet(uuid) to authenticated;

-- 9. RPC tong hop Dashboard (dong bo cong no nhom voi 03_m3_schema.sql)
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
    v_total_balance bigint := 0;
    v_month_income bigint := 0;
    v_month_expense bigint := 0;
    v_owed_to_me bigint := 0;
    v_i_owe bigint := 0;
begin
    if v_user_id is null then
        raise exception 'Unauthenticated';
    end if;

    select coalesce(sum(balance), 0)::bigint into v_total_balance
    from public.wallets
    where user_id = v_user_id;

    select
        coalesce(sum(case when type = 'INCOME' then amount else 0 end), 0)::bigint,
        coalesce(sum(case when type = 'EXPENSE' then amount else 0 end), 0)::bigint
    into v_month_income, v_month_expense
    from public.transactions
    where user_id = v_user_id
      and transaction_date >= v_start
      and transaction_date <= v_end;

    begin
        with my_groups as (
            select group_id
            from public.group_members
            where user_id = v_user_id
        ),
        per_group as (
            select
                mg.group_id,
                coalesce((
                    select sum(e.total_amount)
                    from public.group_expenses e
                    where e.group_id = mg.group_id
                      and e.paid_by = v_user_id
                ), 0)
                - coalesce((
                    select sum(s.owed_amount)
                    from public.group_expense_splits s
                    join public.group_expenses e on e.id = s.expense_id
                    where e.group_id = mg.group_id
                      and s.user_id = v_user_id
                ), 0)
                + coalesce((
                    select sum(st.amount)
                    from public.settlements st
                    where st.group_id = mg.group_id
                      and st.from_user_id = v_user_id
                ), 0)
                - coalesce((
                    select sum(st.amount)
                    from public.settlements st
                    where st.group_id = mg.group_id
                      and st.to_user_id = v_user_id
                ), 0) as net_amount
            from my_groups mg
        )
        select
            coalesce(sum(case when net_amount > 0 then net_amount else 0 end), 0)::bigint,
            coalesce(sum(case when net_amount < 0 then -net_amount else 0 end), 0)::bigint
        into v_owed_to_me, v_i_owe
        from per_group;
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

revoke all on function public.get_dashboard_summary(timestamptz, timestamptz) from public, anon;
grant execute on function public.get_dashboard_summary(timestamptz, timestamptz) to authenticated;
