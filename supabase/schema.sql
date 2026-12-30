-- Optional Supabase PostgreSQL schema for MORNINGOS cloud sync
-- Run inside Supabase SQL Editor (Project > SQL Editor > New query)

create table if not exists public.morningos_tasks (
    id text primary key,
    user_id uuid not null references auth.users(id) on delete cascade,
    title text not null,
    description text not null default '',
    due_epoch_day bigint not null,
    priority text not null default 'MEDIUM',
    category text not null default 'General',
    estimated_minutes integer not null default 30,
    is_completed boolean not null default false,
    completed_at_ms bigint,
    is_top_three boolean not null default false,
    top_three_order integer not null default 0,
    recurrence text not null default 'NONE',
    is_deleted boolean not null default false,
    updated_at_ms bigint not null
);

alter table public.morningos_tasks enable row level security;

create index if not exists idx_morningos_tasks_user on public.morningos_tasks (user_id);

create policy "Users can read own tasks"
    on public.morningos_tasks for select
    using (auth.uid() = user_id);

create policy "Users can insert own tasks"
    on public.morningos_tasks for insert
    with check (auth.uid() = user_id);

create policy "Users can update own tasks"
    on public.morningos_tasks for update
    using (auth.uid() = user_id)
    with check (auth.uid() = user_id);

create policy "Users can delete own tasks"
    on public.morningos_tasks for delete
    using (auth.uid() = user_id);
