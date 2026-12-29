-- Keep the app's data private to registered email/password accounts.
-- Anonymous Supabase Auth sessions are authenticated at the SQL role level,
-- so every Diary Bot policy also checks the reserved is_anonymous JWT claim.
do $$ begin
  -- Existing policy definitions are replaced below with explicit account checks.
end $$;
drop policy if exists "Diary Bot owners can read their entries" on public.diary_bot_entries;
drop policy if exists "Diary Bot owners can insert their entries" on public.diary_bot_entries;
drop policy if exists "Diary Bot owners can update their entries" on public.diary_bot_entries;
drop policy if exists "Diary Bot owners can delete their entries" on public.diary_bot_entries;
create policy "Diary Bot owners can read their entries" on public.diary_bot_entries for select to authenticated using ((select auth.uid())=owner_id and coalesce((select auth.jwt()->>'is_anonymous'),'false')<>'true');
create policy "Diary Bot owners can insert their entries" on public.diary_bot_entries for insert to authenticated with check ((select auth.uid())=owner_id and coalesce((select auth.jwt()->>'is_anonymous'),'false')<>'true');
create policy "Diary Bot owners can update their entries" on public.diary_bot_entries for update to authenticated using ((select auth.uid())=owner_id and coalesce((select auth.jwt()->>'is_anonymous'),'false')<>'true') with check ((select auth.uid())=owner_id and coalesce((select auth.jwt()->>'is_anonymous'),'false')<>'true');
create policy "Diary Bot owners can delete their entries" on public.diary_bot_entries for delete to authenticated using ((select auth.uid())=owner_id and coalesce((select auth.jwt()->>'is_anonymous'),'false')<>'true');

drop policy if exists "Diary Bot profiles visible to registered Diary Bot users" on public.diary_bot_profiles;
drop policy if exists "Diary Bot users create their own profile" on public.diary_bot_profiles;
drop policy if exists "Diary Bot users update their own profile" on public.diary_bot_profiles;
create policy "Diary Bot profiles visible to registered Diary Bot users" on public.diary_bot_profiles for select to authenticated using (coalesce((select auth.jwt()->>'is_anonymous'),'false')<>'true');
create policy "Diary Bot users create their own profile" on public.diary_bot_profiles for insert to authenticated with check ((select auth.uid())=user_id and coalesce((select auth.jwt()->>'is_anonymous'),'false')<>'true');
create policy "Diary Bot users update their own profile" on public.diary_bot_profiles for update to authenticated using ((select auth.uid())=user_id and coalesce((select auth.jwt()->>'is_anonymous'),'false')<>'true') with check ((select auth.uid())=user_id and coalesce((select auth.jwt()->>'is_anonymous'),'false')<>'true');

drop policy if exists "Diary Bot participants read their conversations" on public.diary_bot_conversations;
drop policy if exists "Diary Bot users create conversations they participate in" on public.diary_bot_conversations;
create policy "Diary Bot participants read their conversations" on public.diary_bot_conversations for select to authenticated using ((select auth.uid()) in (user_low,user_high) and coalesce((select auth.jwt()->>'is_anonymous'),'false')<>'true');
create policy "Diary Bot users create conversations they participate in" on public.diary_bot_conversations for insert to authenticated with check ((select auth.uid()) in (user_low,user_high) and coalesce((select auth.jwt()->>'is_anonymous'),'false')<>'true' and exists(select 1 from public.diary_bot_profiles p where p.user_id=user_low) and exists(select 1 from public.diary_bot_profiles p where p.user_id=user_high));

drop policy if exists "Diary Bot participants read private messages" on public.diary_bot_messages;
drop policy if exists "Diary Bot participants send messages as themselves" on public.diary_bot_messages;
drop policy if exists "Diary Bot participants mark messages read" on public.diary_bot_messages;
create policy "Diary Bot participants read private messages" on public.diary_bot_messages for select to authenticated using (coalesce((select auth.jwt()->>'is_anonymous'),'false')<>'true' and exists(select 1 from public.diary_bot_conversations c where c.id=conversation_id and (select auth.uid()) in (c.user_low,c.user_high)));
create policy "Diary Bot participants send messages as themselves" on public.diary_bot_messages for insert to authenticated with check (sender_id=(select auth.uid()) and coalesce((select auth.jwt()->>'is_anonymous'),'false')<>'true' and exists(select 1 from public.diary_bot_conversations c where c.id=conversation_id and (select auth.uid()) in (c.user_low,c.user_high)));
create policy "Diary Bot participants mark messages read" on public.diary_bot_messages for update to authenticated using (coalesce((select auth.jwt()->>'is_anonymous'),'false')<>'true' and exists(select 1 from public.diary_bot_conversations c where c.id=conversation_id and (select auth.uid()) in (c.user_low,c.user_high))) with check (coalesce((select auth.jwt()->>'is_anonymous'),'false')<>'true' and exists(select 1 from public.diary_bot_conversations c where c.id=conversation_id and (select auth.uid()) in (c.user_low,c.user_high)));

drop policy if exists "Diary Bot users read their own relationship indicators" on public.diary_bot_relationships;
drop policy if exists "Diary Bot users create their own relationship indicators" on public.diary_bot_relationships;
drop policy if exists "Diary Bot users update their own relationship indicators" on public.diary_bot_relationships;
create policy "Diary Bot users read their own relationship indicators" on public.diary_bot_relationships for select to authenticated using ((select auth.uid())=user_id and coalesce((select auth.jwt()->>'is_anonymous'),'false')<>'true');
create policy "Diary Bot users create their own relationship indicators" on public.diary_bot_relationships for insert to authenticated with check ((select auth.uid())=user_id and coalesce((select auth.jwt()->>'is_anonymous'),'false')<>'true');
create policy "Diary Bot users update their own relationship indicators" on public.diary_bot_relationships for update to authenticated using ((select auth.uid())=user_id and coalesce((select auth.jwt()->>'is_anonymous'),'false')<>'true') with check ((select auth.uid())=user_id and coalesce((select auth.jwt()->>'is_anonymous'),'false')<>'true');

drop policy if exists "Diary Bot admins can see their own admin grant" on public.diary_bot_admins;
create policy "Diary Bot admins can see their own admin grant" on public.diary_bot_admins for select to authenticated using ((select auth.uid())=user_id and coalesce((select auth.jwt()->>'is_anonymous'),'false')<>'true');
drop policy if exists "Diary Bot users see published app updates" on public.diary_bot_app_updates;
drop policy if exists "Only Diary Bot admins publish app updates" on public.diary_bot_app_updates;
create policy "Diary Bot users see published app updates" on public.diary_bot_app_updates for select to authenticated using (coalesce((select auth.jwt()->>'is_anonymous'),'false')<>'true');
create policy "Only Diary Bot admins publish app updates" on public.diary_bot_app_updates for insert to authenticated with check (published_by=(select auth.uid()) and coalesce((select auth.jwt()->>'is_anonymous'),'false')<>'true' and exists(select 1 from public.diary_bot_admins a where a.user_id=(select auth.uid())));

drop policy if exists "Diary Bot users upload their own avatar" on storage.objects;
drop policy if exists "Diary Bot users update their own avatar" on storage.objects;
create policy "Diary Bot users upload their own avatar" on storage.objects for insert to authenticated with check (bucket_id='diary-bot-avatars' and (storage.foldername(name))[1]=(select auth.uid()::text) and coalesce((select auth.jwt()->>'is_anonymous'),'false')<>'true');
create policy "Diary Bot users update their own avatar" on storage.objects for update to authenticated using (bucket_id='diary-bot-avatars' and (storage.foldername(name))[1]=(select auth.uid()::text) and coalesce((select auth.jwt()->>'is_anonymous'),'false')<>'true') with check (bucket_id='diary-bot-avatars' and (storage.foldername(name))[1]=(select auth.uid()::text) and coalesce((select auth.jwt()->>'is_anonymous'),'false')<>'true');