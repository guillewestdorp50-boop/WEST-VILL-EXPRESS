create table if not exists public.diary_bot_registrations (
 user_id uuid primary key references public.diary_bot_profiles(user_id) on delete cascade,
 display_name text not null,
 registered_at timestamptz not null default now()
);
alter table public.diary_bot_registrations enable row level security;
revoke all on public.diary_bot_registrations from anon,authenticated;
grant select,insert on public.diary_bot_registrations to authenticated;
revoke update,delete on public.diary_bot_registrations from authenticated;
create policy "Diary Bot users register themselves once" on public.diary_bot_registrations for insert to authenticated with check (user_id=(select auth.uid()) and coalesce((select auth.jwt()->>'is_anonymous'),'false')<>'true');
create policy "Only Diary Bot admins view registration records" on public.diary_bot_registrations for select to authenticated using (coalesce((select auth.jwt()->>'is_anonymous'),'false')<>'true' and exists(select 1 from public.diary_bot_admins a where a.user_id=(select auth.uid())));
revoke select on public.diary_bot_profiles from authenticated;
grant select (user_id,display_name,avatar_url,bio,last_seen_at,updated_at) on public.diary_bot_profiles to authenticated;