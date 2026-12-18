-- ============================================================================
-- CoWallet - Module 3 Schema (Quỹ Nhóm & Chia tiền Realtime)
-- File: supabase/migrations/03_m3_schema.sql
-- Bảng: groups, group_members, group_expenses, group_expense_splits, settlements
-- ============================================================================

create extension if not exists "pgcrypto";

-- 1. Bảng groups
create table if not exists public.groups (
    id uuid primary key default gen_random_uuid(),
    name text not null,
    invite_code text not null unique,
    created_by uuid not null references auth.users(id) on delete cascade,
    created_at timestamptz not null default now()
);

-- 2. Bảng group_members
create table if not exists public.group_members (
    id uuid primary key default gen_random_uuid(),
    group_id uuid not null references public.groups(id) on delete cascade,
    user_id uuid not null references auth.users(id) on delete cascade,
    role text not null default 'member' check (role in ('owner', 'member')),
    joined_at timestamptz not null default now(),
    unique (group_id, user_id)
);

-- 3. Bảng group_expenses
create table if not exists public.group_expenses (
    id uuid primary key default gen_random_uuid(),
    group_id uuid not null references public.groups(id) on delete cascade,
    paid_by uuid not null references auth.users(id) on delete cascade,
    title text not null,
    total_amount bigint not null check (total_amount > 0),
    split_type text not null default 'equal' check (split_type in ('equal', 'exact', 'percent')),
    expense_date timestamptz not null default now(),
    note text,
    receipt_url text,
    created_at timestamptz not null default now()
);

-- 4. Bảng group_expense_splits
create table if not exists public.group_expense_splits (
    id uuid primary key default gen_random_uuid(),
    expense_id uuid not null references public.group_expenses(id) on delete cascade,
    user_id uuid not null references auth.users(id) on delete cascade,
    amount bigint not null check (amount >= 0),
    unique (expense_id, user_id)
);

-- 5. Bảng settlements (Lịch sử thanh toán / gạch nợ)
create table if not exists public.settlements (
    id uuid primary key default gen_random_uuid(),
    group_id uuid not null references public.groups(id) on delete cascade,
    from_user_id uuid not null references auth.users(id) on delete cascade,
    to_user_id uuid not null references auth.users(id) on delete cascade,
    amount bigint not null check (amount > 0),
    note text,
    settled_at timestamptz not null default now()
);

-- ============================================================================
-- Indexes
-- ============================================================================
create index if not exists idx_group_members_group_id on public.group_members(group_id);
create index if not exists idx_group_members_user_id on public.group_members(user_id);
create index if not exists idx_group_expenses_group_id on public.group_expenses(group_id);
create index if not exists idx_group_expense_splits_expense_id on public.group_expense_splits(expense_id);
create index if not exists idx_settlements_group_id on public.settlements(group_id);

-- ============================================================================
-- Row Level Security (RLS)
-- ============================================================================
alter table public.groups enable row level security;
alter table public.group_members enable row level security;
alter table public.group_expenses enable row level security;
alter table public.group_expense_splits enable row level security;
alter table public.settlements enable row level security;

-- Helper check member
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

-- Policies: groups
drop policy if exists "groups_select_member" on public.groups;
create policy "groups_select_member" on public.groups
    for select using (public.is_group_member(id) or created_by = auth.uid());

drop policy if exists "groups_insert_auth" on public.groups;
create policy "groups_insert_auth" on public.groups
    for insert with check (auth.uid() = created_by);

drop policy if exists "groups_update_member" on public.groups;
create policy "groups_update_member" on public.groups
    for update using (public.is_group_member(id));

drop policy if exists "groups_delete_owner" on public.groups;
create policy "groups_delete_owner" on public.groups
    for delete using (created_by = auth.uid());

-- Policies: group_members
drop policy if exists "group_members_select_member" on public.group_members;
create policy "group_members_select_member" on public.group_members
    for select using (public.is_group_member(group_id) or user_id = auth.uid());

drop policy if exists "group_members_insert_self_or_owner" on public.group_members;
create policy "group_members_insert_self_or_owner" on public.group_members
    for insert with check (user_id = auth.uid() or public.is_group_member(group_id));

drop policy if exists "group_members_delete_self" on public.group_members;
create policy "group_members_delete_self" on public.group_members
    for delete using (user_id = auth.uid());

-- Policies: group_expenses
drop policy if exists "group_expenses_all_member" on public.group_expenses;
create policy "group_expenses_all_member" on public.group_expenses
    for all using (public.is_group_member(group_id))
    with check (public.is_group_member(group_id));

-- Policies: group_expense_splits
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

-- Policies: settlements
drop policy if exists "settlements_all_member" on public.settlements;
create policy "settlements_all_member" on public.settlements
    for all using (public.is_group_member(group_id))
    with check (public.is_group_member(group_id));

-- ============================================================================
-- RPC: settle_group_debt (Atomic gạch nợ nhóm)
-- ============================================================================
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

-- ============================================================================
-- Realtime Publication
-- ============================================================================
alter publication supabase_realtime add table public.group_expenses;
alter publication supabase_realtime add table public.group_expense_splits;
alter publication supabase_realtime add table public.settlements;
alter publication supabase_realtime add table public.group_members;
