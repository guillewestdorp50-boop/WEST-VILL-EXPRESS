drop policy if exists "Diary Bot profiles visible to registered Diary Bot users" on public.diary_bot_profiles;
create policy "Diary Bot profiles visible to registered Diary Bot users" on public.diary_bot_profiles for select to authenticated
using (coalesce((select auth.jwt()->>'is_anonymous'),'false')<>'true' and ((select auth.uid())=user_id or exists(select 1 from public.diary_bot_registrations r where r.user_id=(select auth.uid()))));
drop policy if exists "Only Diary Bot admins view registration records" on public.diary_bot_registrations;
create policy "Diary Bot users and admins view permitted registration records" on public.diary_bot_registrations for select to authenticated
using (coalesce((select auth.jwt()->>'is_anonymous'),'false')<>'true' and ((select auth.uid())=user_id or exists(select 1 from public.diary_bot_admins a where a.user_id=(select auth.uid()))));
drop policy if exists "Diary Bot users see published app updates" on public.diary_bot_app_updates;
create policy "Only registered Diary Bot users see published app updates" on public.diary_bot_app_updates for select to authenticated
using (coalesce((select auth.jwt()->>'is_anonymous'),'false')<>'true' and exists(select 1 from public.diary_bot_registrations r where r.user_id=(select auth.uid())));