-- ============================================================================
-- CoWallet - Module 4 Schema (TV4: Ngan sach thang)
-- Khop voi core/model/Budget.java va budget/BudgetApi.java
-- Idempotent: an toan chay lai nhieu lan tren Supabase SQL Editor / CLI
-- ============================================================================

create extension if not exists pgcrypto;

-- 1. Bang budgets (M4 so huu ghi; M2 doc neu can hien tom tat)
create table if not exists public.budgets (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    category_id uuid not null references public.categories(id) on delete cascade,
    month_key text not null check (month_key ~ '^\d{4}-\d{2}$'),
    limit_amount bigint not null check (limit_amount > 0),
    created_at timestamptz not null default now(),
    unique (user_id, category_id, month_key)
);

create index if not exists idx_budgets_user_month
    on public.budgets (user_id, month_key);

create index if not exists idx_budgets_category_id
    on public.budgets (category_id);

-- 2. Quyen cho role authenticated
grant select, insert, update, delete on public.budgets to authenticated;

-- 3. Row Level Security
alter table public.budgets enable row level security;

drop policy if exists "m4_budgets_all_own" on public.budgets;
create policy "m4_budgets_all_own" on public.budgets
    for all to authenticated
    using (user_id = (select auth.uid()))
    with check (user_id = (select auth.uid()));

-- ============================================================================
-- 4. Bang reminders (M4: Nhac nho chi tieu - khop ReminderApi & AnalyticsReminder)
-- ============================================================================
create table if not exists public.reminders (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    title text not null,
    message text not null default '',
    remind_at timestamptz not null,
    is_enabled boolean not null default true,
    created_at timestamptz not null default now()
);

create index if not exists idx_reminders_user_remind_at
    on public.reminders (user_id, remind_at);

grant select, insert, update, delete on public.reminders to authenticated;

alter table public.reminders enable row level security;

drop policy if exists "Users can view own reminders" on public.reminders;
drop policy if exists "Users can insert own reminders" on public.reminders;
drop policy if exists "Users can update own reminders" on public.reminders;
drop policy if exists "Users can delete own reminders" on public.reminders;
drop policy if exists "m4_reminders_all_own" on public.reminders;
create policy "m4_reminders_all_own" on public.reminders
    for all to authenticated
    using (user_id = (select auth.uid()))
    with check (user_id = (select auth.uid()));
