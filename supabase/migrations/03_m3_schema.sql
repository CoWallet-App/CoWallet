-- ============================================================================
-- CoWallet - Module 3 Schema (TV3: Quy Nhom, Chia tien Realtime & Gach no)
-- Khop voi core/model/ (Group, GroupMember, GroupExpense, GroupExpenseSplit, Settlement)
-- Idempotent: an toan chay lai nhieu lan tren Supabase SQL Editor / CLI
-- ============================================================================

create extension if not exists pgcrypto;

-- 1. Bang groups
create table if not exists public.groups (
    id uuid primary key default gen_random_uuid(),
    name text not null,
    description text not null default '',
    invite_code text not null unique default upper(substr(md5(gen_random_uuid()::text), 1, 6)),
    created_by uuid not null references auth.users(id) on delete cascade,
    created_at timestamptz not null default now()
);

create index if not exists idx_groups_created_by
    on public.groups (created_by);

-- 2. Bang group_members
create table if not exists public.group_members (
    id uuid primary key default gen_random_uuid(),
    group_id uuid not null references public.groups(id) on delete cascade,
    user_id uuid not null references auth.users(id) on delete cascade,
    role text not null default 'MEMBER' check (role in ('ADMIN', 'MEMBER')),
    joined_at timestamptz not null default now(),
    unique (group_id, user_id)
);

create index if not exists idx_group_members_group_id
    on public.group_members (group_id);

create index if not exists idx_group_members_user_id
    on public.group_members (user_id);

-- 3. Bang group_expenses (bat Realtime)
create table if not exists public.group_expenses (
    id uuid primary key default gen_random_uuid(),
    group_id uuid not null references public.groups(id) on delete cascade,
    paid_by uuid not null references auth.users(id) on delete cascade,
    title text not null,
    total_amount bigint not null check (total_amount > 0),
    split_type text not null default 'EQUAL' check (split_type in ('EQUAL', 'EXACT', 'PERCENT')),
    expense_date timestamptz not null default now(),
    note text not null default '',
    created_at timestamptz not null default now()
);

create index if not exists idx_group_expenses_group_date
    on public.group_expenses (group_id, expense_date desc);

create index if not exists idx_group_expenses_paid_by
    on public.group_expenses (paid_by);

-- 4. Bang group_expense_splits (bat Realtime)
create table if not exists public.group_expense_splits (
    id uuid primary key default gen_random_uuid(),
    expense_id uuid not null references public.group_expenses(id) on delete cascade,
    user_id uuid not null references auth.users(id) on delete cascade,
    owed_amount bigint not null check (owed_amount >= 0),
    percent double precision not null default 0 check (percent >= 0 and percent <= 100),
    unique (expense_id, user_id)
);

create index if not exists idx_group_expense_splits_expense_id
    on public.group_expense_splits (expense_id);

create index if not exists idx_group_expense_splits_user_id
    on public.group_expense_splits (user_id);

-- 5. Bang settlements (bat Realtime)
create table if not exists public.settlements (
    id uuid primary key default gen_random_uuid(),
    group_id uuid not null references public.groups(id) on delete cascade,
    from_user_id uuid not null references auth.users(id) on delete cascade,
    to_user_id uuid not null references auth.users(id) on delete cascade,
    amount bigint not null check (amount > 0),
    note text not null default '',
    settled_at timestamptz not null default now(),
    check (from_user_id <> to_user_id)
);

create index if not exists idx_settlements_group_id
    on public.settlements (group_id, settled_at desc);

create index if not exists idx_settlements_from_user
    on public.settlements (from_user_id);

create index if not exists idx_settlements_to_user
    on public.settlements (to_user_id);

-- 6. Quyen cho role authenticated
grant select, insert, update, delete on public.groups to authenticated;
grant select, insert, update, delete on public.group_members to authenticated;
grant select, insert, update, delete on public.group_expenses to authenticated;
grant select, insert, update, delete on public.group_expense_splits to authenticated;
grant select, insert, update, delete on public.settlements to authenticated;

-- 7. Helper kiem tra thanh vien nhom (SECURITY DEFINER tranh de quy RLS)
create or replace function public.is_group_member(p_group_id uuid)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
    select exists (
        select 1
        from public.group_members gm
        where gm.group_id = p_group_id
          and gm.user_id = auth.uid()
    );
$$;

revoke all on function public.is_group_member(uuid) from public, anon;
grant execute on function public.is_group_member(uuid) to authenticated;

-- Tu dong them nguoi tao nhom vao group_members voi vai tro ADMIN
create or replace function public.handle_new_group()
returns trigger
language plpgsql
security definer
set search_path = public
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

revoke all on function public.handle_new_group() from public, anon, authenticated;

-- Trigger tự động chuyển quyền ADMIN khi ADMIN rời nhóm hoặc xóa nhóm nếu còn 0 người
create or replace function public.handle_member_left()
returns trigger
language plpgsql
security definer
set search_path = public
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

revoke all on function public.handle_member_left() from public, anon, authenticated;

-- 8. Row Level Security cho 5 bang nhom
alter table public.groups enable row level security;
alter table public.group_members enable row level security;
alter table public.group_expenses enable row level security;
alter table public.group_expense_splits enable row level security;
alter table public.settlements enable row level security;

-- groups
drop policy if exists "m3_groups_select" on public.groups;
create policy "m3_groups_select" on public.groups
    for select to authenticated
    using (created_by = (select auth.uid()) or public.is_group_member(id));

drop policy if exists "m3_groups_insert" on public.groups;
create policy "m3_groups_insert" on public.groups
    for insert to authenticated
    with check (created_by = (select auth.uid()));

drop policy if exists "m3_groups_update" on public.groups;
create policy "m3_groups_update" on public.groups
    for update to authenticated
    using (public.is_group_member(id))
    with check (public.is_group_member(id));

drop policy if exists "m3_groups_delete" on public.groups;
create policy "m3_groups_delete" on public.groups
    for delete to authenticated
    using (created_by = (select auth.uid()));

-- group_members
drop policy if exists "m3_group_members_select" on public.group_members;
create policy "m3_group_members_select" on public.group_members
    for select to authenticated
    using (public.is_group_member(group_id));

drop policy if exists "m3_group_members_insert" on public.group_members;
create policy "m3_group_members_insert" on public.group_members
    for insert to authenticated
    with check (user_id = (select auth.uid()) or public.is_group_member(group_id));

drop policy if exists "m3_group_members_delete" on public.group_members;
create policy "m3_group_members_delete" on public.group_members
    for delete to authenticated
    using (user_id = (select auth.uid()) or public.is_group_member(group_id));

-- group_expenses
drop policy if exists "m3_group_expenses_all" on public.group_expenses;
create policy "m3_group_expenses_all" on public.group_expenses
    for all to authenticated
    using (public.is_group_member(group_id))
    with check (public.is_group_member(group_id));

-- group_expense_splits
drop policy if exists "m3_group_expense_splits_all" on public.group_expense_splits;
create policy "m3_group_expense_splits_all" on public.group_expense_splits
    for all to authenticated
    using (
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

-- settlements
drop policy if exists "m3_settlements_all" on public.settlements;
create policy "m3_settlements_all" on public.settlements
    for all to authenticated
    using (public.is_group_member(group_id))
    with check (public.is_group_member(group_id));

-- 9. RPC tham gia nhom bang ma moi 6 ky tu (hoac quet QR)
create or replace function public.join_group_by_code(
    p_invite_code text
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_user_id uuid := auth.uid();
    v_group public.groups%rowtype;
begin
    if v_user_id is null then
        raise exception 'Unauthenticated';
    end if;

    select * into v_group
    from public.groups
    where upper(invite_code) = upper(trim(coalesce(p_invite_code, '')));

    if not found then
        raise exception 'Invalid invite code';
    end if;

    insert into public.group_members (group_id, user_id, role)
    values (v_group.id, v_user_id, 'MEMBER')
    on conflict (group_id, user_id) do nothing;

    return to_jsonb(v_group);
end;
$$;

revoke all on function public.join_group_by_code(text) from public, anon;
grant execute on function public.join_group_by_code(text) to authenticated;

-- 10. RPC gach no nhom (atomic)
create or replace function public.settle_group_debt(
    p_group_id uuid,
    p_from_user_id uuid,
    p_to_user_id uuid,
    p_amount bigint,
    p_note text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_user_id uuid := auth.uid();
    v_saved public.settlements%rowtype;
begin
    if v_user_id is null then
        raise exception 'Unauthenticated';
    end if;

    if not public.is_group_member(p_group_id) then
        raise exception 'Access denied: not a group member';
    end if;

    if p_from_user_id = p_to_user_id then
        raise exception 'Payer and receiver must be different';
    end if;

    if p_amount is null or p_amount <= 0 then
        raise exception 'Settlement amount must be greater than zero';
    end if;

    insert into public.settlements (group_id, from_user_id, to_user_id, amount, note)
    values (p_group_id, p_from_user_id, p_to_user_id, p_amount, coalesce(p_note, ''))
    returning * into v_saved;

    return to_jsonb(v_saved);
end;
$$;

revoke all on function public.settle_group_debt(uuid, uuid, uuid, bigint, text) from public, anon;
grant execute on function public.settle_group_debt(uuid, uuid, uuid, bigint, text) to authenticated;

-- 11. Bat Supabase Realtime cho cac bang nhom (dong bo 2 dien thoai that)
do $$
declare
    v_table text;
begin
    foreach v_table in array array['group_members', 'group_expenses', 'group_expense_splits', 'settlements']
    loop
        if not exists (
            select 1 from pg_publication_tables
            where pubname = 'supabase_realtime'
              and schemaname = 'public'
              and tablename = v_table
        ) then
            execute format('alter publication supabase_realtime add table public.%I', v_table);
        end if;
    end loop;
exception when undefined_object then
    null;
end $$;
