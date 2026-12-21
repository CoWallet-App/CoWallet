-- ============================================================================
-- CoWallet - Module 3 Schema (Quỹ Nhóm & Chia tiền Realtime)
-- File: supabase/migrations/03_m3_schema.sql
-- ============================================================================

create extension if not exists "pgcrypto";

create table if not exists public.groups (
    id uuid primary key default gen_random_uuid(),
    name text not null,
    description text,
    invite_code text not null unique,
    created_by uuid not null references auth.users(id) on delete cascade,
    created_at timestamptz not null default now()
);

create table if not exists public.group_members (
    id uuid primary key default gen_random_uuid(),
    group_id uuid not null references public.groups(id) on delete cascade,
    user_id uuid not null references auth.users(id) on delete cascade,
    role text not null default 'MEMBER' check (role in ('ADMIN', 'MEMBER')),
    joined_at timestamptz not null default now(),
    unique (group_id, user_id)
);

create table if not exists public.group_expenses (
    id uuid primary key default gen_random_uuid(),
    group_id uuid not null references public.groups(id) on delete cascade,
    paid_by uuid not null references auth.users(id) on delete cascade,
    title text not null,
    total_amount bigint not null check (total_amount > 0),
    split_type text not null default 'EQUAL' check (split_type in ('EQUAL', 'EXACT', 'PERCENT')),
    expense_date timestamptz not null default now(),
    note text,
    created_at timestamptz not null default now()
);

create table if not exists public.group_expense_splits (
    id uuid primary key default gen_random_uuid(),
    expense_id uuid not null references public.group_expenses(id) on delete cascade,
    user_id uuid not null references auth.users(id) on delete cascade,
    owed_amount bigint not null check (owed_amount >= 0),
    percent double precision not null default 0,
    unique (expense_id, user_id)
);

create table if not exists public.settlements (
    id uuid primary key default gen_random_uuid(),
    group_id uuid not null references public.groups(id) on delete cascade,
    from_user_id uuid not null references auth.users(id) on delete cascade,
    to_user_id uuid not null references auth.users(id) on delete cascade,
    amount bigint not null check (amount > 0),
    note text,
    settled_at timestamptz not null default now()
);

-- Trigger tự động thêm người tạo nhóm làm ADMIN
create or replace function public.handle_new_group()
returns trigger
language plpgsql
security definer
as $$
begin
    insert into public.group_members (group_id, user_id, role)
    values (new.id, new.created_by, 'ADMIN')
    on conflict (group_id, user_id) do nothing;
    return new;
end;
$$;

drop trigger if exists on_group_created on public.groups;
create trigger on_group_created
    after insert on public.groups
    for each row execute function public.handle_new_group();

-- Trigger tự động chuyển quyền ADMIN khi ADMIN rời nhóm hoặc xóa nhóm nếu còn 0 người
create or replace function public.handle_member_left()
returns trigger
language plpgsql
security definer
as $$
declare
    v_next_user_id uuid;
begin
    select user_id into v_next_user_id
    from public.group_members
    where group_id = old.group_id
    order by joined_at asc
    limit 1;

    if v_next_user_id is null then
        delete from public.groups where id = old.group_id;
    elsif old.role = 'ADMIN' then
        update public.group_members
        set role = 'ADMIN'
        where group_id = old.group_id and user_id = v_next_user_id;
    end if;

    return old;
end;
$$;

drop trigger if exists on_group_member_deleted on public.group_members;
create trigger on_group_member_deleted
    after delete on public.group_members
    for each row execute function public.handle_member_left();

-- RLS
alter table public.groups enable row level security;
alter table public.group_members enable row level security;
alter table public.group_expenses enable row level security;
alter table public.group_expense_splits enable row level security;
alter table public.settlements enable row level security;

create or replace function public.is_group_member(p_group_id uuid)
returns boolean
language sql
security definer
stable
as $$
    select exists (
        select 1 from public.group_members
        where group_id = p_group_id and user_id = auth.uid()
    );
$$;

drop policy if exists "groups_select_member" on public.groups;
create policy "groups_select_member" on public.groups
    for select using (public.is_group_member(id) or created_by = auth.uid());

drop policy if exists "groups_insert_auth" on public.groups;
create policy "groups_insert_auth" on public.groups
    for insert with check (auth.uid() = created_by);

drop policy if exists "groups_update_member" on public.groups;
create policy "groups_update_member" on public.groups
    for update using (public.is_group_member(id));

drop policy if exists "group_members_select_member" on public.group_members;
create policy "group_members_select_member" on public.group_members
    for select using (public.is_group_member(group_id) or user_id = auth.uid());

drop policy if exists "group_members_delete_self" on public.group_members;
create policy "group_members_delete_self" on public.group_members
    for delete using (user_id = auth.uid());

drop policy if exists "group_expenses_all_member" on public.group_expenses;
create policy "group_expenses_all_member" on public.group_expenses
    for all using (public.is_group_member(group_id))
    with check (public.is_group_member(group_id));

drop policy if exists "group_expense_splits_all_member" on public.group_expense_splits;
create policy "group_expense_splits_all_member" on public.group_expense_splits
    for all using (
        exists (
            select 1 from public.group_expenses e
            where e.id = expense_id and public.is_group_member(e.group_id)
        )
    )
    with check (
        exists (
            select 1 from public.group_expenses e
            where e.id = expense_id and public.is_group_member(e.group_id)
        )
    );

drop policy if exists "settlements_all_member" on public.settlements;
create policy "settlements_all_member" on public.settlements
    for all using (public.is_group_member(group_id))
    with check (public.is_group_member(group_id));

-- RPC: join_group_by_code
create or replace function public.join_group_by_code(p_invite_code text)
returns json
language plpgsql
security definer
as $$
declare
    v_group public.groups%rowtype;
begin
    select * into v_group
    from public.groups
    where upper(invite_code) = upper(trim(p_invite_code))
    limit 1;

    if v_group.id is null then
        raise exception 'Không tìm thấy nhóm với mã mời này';
    end if;

    insert into public.group_members (group_id, user_id, role)
    values (v_group.id, auth.uid(), 'MEMBER')
    on conflict (group_id, user_id) do nothing;

    return row_to_json(v_group);
end;
$$;

-- RPC: settle_group_debt
create or replace function public.settle_group_debt(
    p_group_id uuid,
    p_from_user_id uuid,
    p_to_user_id uuid,
    p_amount bigint,
    p_note text default null
)
returns uuid
language plpgsql
security definer
as $$
declare
    v_settlement_id uuid;
begin
    if p_amount <= 0 then
        raise exception 'Số tiền thanh toán phải lớn hơn 0';
    end if;

    if not public.is_group_member(p_group_id) then
        raise exception 'Bạn không phải thành viên của nhóm này';
    end if;

    insert into public.settlements (group_id, from_user_id, to_user_id, amount, note)
    values (p_group_id, p_from_user_id, p_to_user_id, p_amount, p_note)
    returning id into v_settlement_id;

    return v_settlement_id;
end;
$$;

alter publication supabase_realtime add table public.group_expenses;
alter publication supabase_realtime add table public.group_expense_splits;
alter publication supabase_realtime add table public.settlements;
alter publication supabase_realtime add table public.group_members;
