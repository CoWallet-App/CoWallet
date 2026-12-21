-- ============================================================================
-- CoWallet - Module 1 Schema (TV1: Tai khoan, Vi tien & Muc tieu Tiet kiem)
-- Idempotent: an toan chay lai nhieu lan tren Supabase SQL Editor / CLI
-- ============================================================================

create extension if not exists pgcrypto;

-- 1. Bang profiles (M1 so huu ghi; M2, M3, M4 doc de hien thi ten/avatar/STK)
create table if not exists public.profiles (
    id uuid primary key references auth.users(id) on delete cascade,
    email text,
    full_name text,
    avatar_url text,
    phone text,
    bank_name text,
    bank_account_no text,
    created_at timestamptz not null default now()
);

-- 2. Bang wallets (M1 so huu ghi; M2, M4 doc; RPC M1/M2 cap nhat so du)
create table if not exists public.wallets (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    name text not null,
    type text not null default 'CASH' check (type in ('CASH', 'BANK', 'EWALLET')),
    balance bigint not null default 0,
    icon text default 'ic_wallet_cash',
    color_hex text default '#2563EB',
    created_at timestamptz not null default now()
);

create index if not exists idx_wallets_user_id
    on public.wallets (user_id, created_at asc);

-- 3. Bang saving_goals (M1 so huu ghi; M2, M4 doc)
create table if not exists public.saving_goals (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    name text not null,
    target_amount bigint not null check (target_amount > 0),
    current_amount bigint not null default 0 check (current_amount >= 0),
    deadline date,
    created_at timestamptz not null default now()
);

create index if not exists idx_saving_goals_user_id
    on public.saving_goals (user_id, created_at desc);

-- 4. Quyen bang cho nguoi dung da dang nhap (khong mo cho anon)
grant usage on schema public to authenticated;
grant select, insert, update, delete on public.profiles to authenticated;
grant select, insert, update, delete on public.wallets to authenticated;
grant select, insert, update, delete on public.saving_goals to authenticated;

-- 5. Tu dong tao profile khi user dang ky qua Email / Google OAuth
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
    insert into public.profiles (id, email, full_name, avatar_url)
    values (
        new.id,
        new.email,
        coalesce(
            nullif(trim(new.raw_user_meta_data ->> 'full_name'), ''),
            nullif(trim(new.raw_user_meta_data ->> 'name'), ''),
            split_part(coalesce(new.email, ''), '@', 1)
        ),
        coalesce(
            nullif(trim(new.raw_user_meta_data ->> 'avatar_url'), ''),
            nullif(trim(new.raw_user_meta_data ->> 'picture'), '')
        )
    )
    on conflict (id) do update
    set
        email = coalesce(excluded.email, public.profiles.email),
        full_name = coalesce(nullif(public.profiles.full_name, ''), excluded.full_name),
        avatar_url = coalesce(public.profiles.avatar_url, excluded.avatar_url);

    if not exists (select 1 from public.wallets where user_id = new.id) then
        insert into public.wallets (user_id, name, type, balance, icon, color_hex)
        values (new.id, 'Ví Tiền mặt', 'CASH', 0, 'cash', '#FF628B');
    end if;

    return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
    after insert on auth.users
    for each row execute function public.handle_new_user();

revoke all on function public.handle_new_user() from public, anon, authenticated;

-- 6. Row Level Security (dung (select auth.uid()) de toi uu initplan)
alter table public.profiles enable row level security;
alter table public.wallets enable row level security;
alter table public.saving_goals enable row level security;

-- profiles: moi thanh vien da dang nhap duoc doc profile (phuc vu M3 xem ten/STK nhom), chi chu so huu duoc sua
drop policy if exists "profiles_select_all_auth" on public.profiles;
drop policy if exists "profiles_select_authenticated" on public.profiles;
drop policy if exists "profiles_select_own" on public.profiles;
create policy "profiles_select_authenticated" on public.profiles
    for select to authenticated
    using (true);

drop policy if exists "profiles_insert_own" on public.profiles;
create policy "profiles_insert_own" on public.profiles
    for insert to authenticated
    with check (id = (select auth.uid()));

drop policy if exists "profiles_update_own" on public.profiles;
create policy "profiles_update_own" on public.profiles
    for update to authenticated
    using (id = (select auth.uid()))
    with check (id = (select auth.uid()));

drop policy if exists "profiles_delete_own" on public.profiles;
create policy "profiles_delete_own" on public.profiles
    for delete to authenticated
    using (id = (select auth.uid()));

-- wallets: chi chu so huu doc/ghi
drop policy if exists "wallets_all_own" on public.wallets;
create policy "wallets_all_own" on public.wallets
    for all to authenticated
    using (user_id = (select auth.uid()))
    with check (user_id = (select auth.uid()));

-- saving_goals: chi chu so huu doc/ghi
drop policy if exists "saving_goals_all_own" on public.saving_goals;
create policy "saving_goals_all_own" on public.saving_goals
    for all to authenticated
    using (user_id = (select auth.uid()))
    with check (user_id = (select auth.uid()));

-- 7. RPC chuyen tien noi bo giua 2 vi (atomic, chong deadlock)
create or replace function public.transfer_wallet(
    p_from_wallet_id uuid,
    p_to_wallet_id uuid,
    p_amount bigint,
    p_note text default ''
)
returns void
language plpgsql
security definer
set search_path = public
as $$
declare
    v_user_id uuid := auth.uid();
    v_from_balance bigint;
    v_to_exists boolean;
begin
    if v_user_id is null then
        raise exception 'Unauthenticated';
    end if;

    if p_from_wallet_id is null or p_to_wallet_id is null then
        raise exception 'Wallet IDs are required';
    end if;

    if p_from_wallet_id = p_to_wallet_id then
        raise exception 'Source and destination wallets must be different';
    end if;

    if p_amount is null or p_amount <= 0 then
        raise exception 'Transfer amount must be greater than zero';
    end if;

    -- Khoa 2 vi theo thu tu id co dinh de tranh deadlock
    perform 1
    from public.wallets
    where id in (p_from_wallet_id, p_to_wallet_id)
      and user_id = v_user_id
    order by id
    for update;

    select balance into v_from_balance
    from public.wallets
    where id = p_from_wallet_id and user_id = v_user_id;

    if not found then
        raise exception 'Source wallet not found or access denied';
    end if;

    select exists(
        select 1 from public.wallets
        where id = p_to_wallet_id and user_id = v_user_id
    ) into v_to_exists;

    if not v_to_exists then
        raise exception 'Destination wallet not found or access denied';
    end if;

    if v_from_balance < p_amount then
        raise exception 'Insufficient wallet balance';
    end if;

    update public.wallets
    set balance = balance - p_amount
    where id = p_from_wallet_id and user_id = v_user_id;

    update public.wallets
    set balance = balance + p_amount
    where id = p_to_wallet_id and user_id = v_user_id;
end;
$$;

revoke all on function public.transfer_wallet(uuid, uuid, bigint, text) from public, anon;
grant execute on function public.transfer_wallet(uuid, uuid, bigint, text) to authenticated;

-- 8. RPC nap tien tu vi vao muc tieu tiet kiem (atomic)
create or replace function public.contribute_saving_goal(
    p_goal_id uuid,
    p_wallet_id uuid,
    p_amount bigint
)
returns void
language plpgsql
security definer
set search_path = public
as $$
declare
    v_user_id uuid := auth.uid();
    v_wallet_balance bigint;
begin
    if v_user_id is null then
        raise exception 'Unauthenticated';
    end if;

    if p_goal_id is null or p_wallet_id is null then
        raise exception 'Goal ID and Wallet ID are required';
    end if;

    if p_amount is null or p_amount <= 0 then
        raise exception 'Contribution amount must be greater than zero';
    end if;

    select balance into v_wallet_balance
    from public.wallets
    where id = p_wallet_id and user_id = v_user_id
    for update;

    if not found then
        raise exception 'Wallet not found or access denied';
    end if;

    if v_wallet_balance < p_amount then
        raise exception 'Insufficient wallet balance';
    end if;

    perform 1
    from public.saving_goals
    where id = p_goal_id and user_id = v_user_id
    for update;

    if not found then
        raise exception 'Saving goal not found or access denied';
    end if;

    update public.wallets
    set balance = balance - p_amount
    where id = p_wallet_id and user_id = v_user_id;

    update public.saving_goals
    set current_amount = current_amount + p_amount
    where id = p_goal_id and user_id = v_user_id;
end;
$$;

revoke all on function public.contribute_saving_goal(uuid, uuid, bigint) from public, anon;
grant execute on function public.contribute_saving_goal(uuid, uuid, bigint) to authenticated;

-- 9. Supabase Storage bucket 'avatars' & policies (path: <user_id>/avatar_*.jpg)
insert into storage.buckets (id, name, public)
values ('avatars', 'avatars', true)
on conflict (id) do update set public = true;

drop policy if exists "avatars_public_read" on storage.objects;
create policy "avatars_public_read" on storage.objects
    for select to public
    using (bucket_id = 'avatars');

drop policy if exists "avatars_owner_insert" on storage.objects;
create policy "avatars_owner_insert" on storage.objects
    for insert to authenticated
    with check (
        bucket_id = 'avatars'
        and (storage.foldername(name))[1] = (select auth.uid())::text
    );

drop policy if exists "avatars_owner_update" on storage.objects;
create policy "avatars_owner_update" on storage.objects
    for update to authenticated
    using (
        bucket_id = 'avatars'
        and (storage.foldername(name))[1] = (select auth.uid())::text
    )
    with check (
        bucket_id = 'avatars'
        and (storage.foldername(name))[1] = (select auth.uid())::text
    );

drop policy if exists "avatars_owner_delete" on storage.objects;
create policy "avatars_owner_delete" on storage.objects
    for delete to authenticated
    using (
        bucket_id = 'avatars'
        and (storage.foldername(name))[1] = (select auth.uid())::text
    );
