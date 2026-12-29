drop policy if exists "Diary Bot participants update conversation activity" on public.diary_bot_conversations;
revoke update on public.diary_bot_conversations from authenticated;
drop policy if exists "Diary Bot participants mark received messages read" on public.diary_bot_messages;
revoke update on public.diary_bot_messages from authenticated;
grant update (read_at) on public.diary_bot_messages to authenticated;
create policy "Diary Bot participants mark messages read" on public.diary_bot_messages for update to authenticated
using (exists(select 1 from public.diary_bot_conversations c where c.id=conversation_id and (select auth.uid()) in (c.user_low,c.user_high)))
with check (exists(select 1 from public.diary_bot_conversations c where c.id=conversation_id and (select auth.uid()) in (c.user_low,c.user_high)));
insert into storage.buckets (id,name,public,file_size_limit,allowed_mime_types)
values ('diary-bot-avatars','diary-bot-avatars',true,3145728,array['image/jpeg','image/png','image/webp'])
on conflict(id) do nothing;
create policy "Diary Bot users upload their own avatar" on storage.objects for insert to authenticated
with check (bucket_id='diary-bot-avatars' and (storage.foldername(name))[1]=(select auth.uid()::text));
create policy "Diary Bot users update their own avatar" on storage.objects for update to authenticated
using (bucket_id='diary-bot-avatars' and (storage.foldername(name))[1]=(select auth.uid()::text))
with check (bucket_id='diary-bot-avatars' and (storage.foldername(name))[1]=(select auth.uid()::text));