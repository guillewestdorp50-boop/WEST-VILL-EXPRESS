create table if not exists public.diary_bot_entries (
  owner_id uuid not null references auth.users(id) on delete cascade,
  id text not null,
  body text not null,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  primary key (owner_id, id)
);

alter table public.diary_bot_entries enable row level security;
grant select, insert, update, delete on public.diary_bot_entries to authenticated;

create policy "Diary Bot owners can read their entries"
on public.diary_bot_entries for select to authenticated
using ((select auth.uid()) = owner_id);

create policy "Diary Bot owners can insert their entries"
on public.diary_bot_entries for insert to authenticated
with check ((select auth.uid()) = owner_id);

create policy "Diary Bot owners can update their entries"
on public.diary_bot_entries for update to authenticated
using ((select auth.uid()) = owner_id)
with check ((select auth.uid()) = owner_id);

create policy "Diary Bot owners can delete their entries"
on public.diary_bot_entries for delete to authenticated
using ((select auth.uid()) = owner_id);