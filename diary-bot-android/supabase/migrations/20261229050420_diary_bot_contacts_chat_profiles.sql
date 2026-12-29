create table if not exists public.diary_bot_profiles (
 user_id uuid primary key references auth.users(id) on delete cascade,
 display_name text not null check (char_length(display_name) between 1 and 60),
 avatar_url text,
 bio text not null default '' check (char_length(bio) <= 500),
 registered_at timestamptz not null default now(),
 last_seen_at timestamptz,
 updated_at timestamptz not null default now()
);
alter table public.diary_bot_profiles enable row level security;
grant select, insert, update on public.diary_bot_profiles to authenticated;
create policy "Diary Bot profiles visible to registered Diary Bot users" on public.diary_bot_profiles for select to authenticated using (true);
create policy "Diary Bot users create their own profile" on public.diary_bot_profiles for insert to authenticated with check ((select auth.uid())=user_id);
create policy "Diary Bot users update their own profile" on public.diary_bot_profiles for update to authenticated using ((select auth.uid())=user_id) with check ((select auth.uid())=user_id);

create table if not exists public.diary_bot_conversations (
 id uuid primary key default gen_random_uuid(),
 user_low uuid not null references public.diary_bot_profiles(user_id) on delete cascade,
 user_high uuid not null references public.diary_bot_profiles(user_id) on delete cascade,
 created_at timestamptz not null default now(),
 last_message_at timestamptz,
 constraint diary_bot_conversation_pair_order check (user_low < user_high),
 constraint diary_bot_unique_pair unique (user_low,user_high)
);
alter table public.diary_bot_conversations enable row level security;
grant select,insert,update on public.diary_bot_conversations to authenticated;
create policy "Diary Bot participants read their conversations" on public.diary_bot_conversations for select to authenticated using ((select auth.uid()) in (user_low,user_high));
create policy "Diary Bot users create conversations they participate in" on public.diary_bot_conversations for insert to authenticated with check ((select auth.uid()) in (user_low,user_high) and exists(select 1 from public.diary_bot_profiles p where p.user_id=user_low) and exists(select 1 from public.diary_bot_profiles p where p.user_id=user_high));

create table if not exists public.diary_bot_messages (
 id uuid primary key default gen_random_uuid(),
 conversation_id uuid not null references public.diary_bot_conversations(id) on delete cascade,
 sender_id uuid not null references public.diary_bot_profiles(user_id) on delete cascade,
 body text not null check (char_length(body) between 1 and 5000),
 created_at timestamptz not null default now(),
 read_at timestamptz
);
create index if not exists diary_bot_messages_conversation_created_idx on public.diary_bot_messages(conversation_id,created_at);
alter table public.diary_bot_messages enable row level security;
grant select,insert,update,delete on public.diary_bot_messages to authenticated;
create policy "Diary Bot participants read private messages" on public.diary_bot_messages for select to authenticated using (exists(select 1 from public.diary_bot_conversations c where c.id=conversation_id and (select auth.uid()) in (c.user_low,c.user_high)));
create policy "Diary Bot participants send messages as themselves" on public.diary_bot_messages for insert to authenticated with check (sender_id=(select auth.uid()) and exists(select 1 from public.diary_bot_conversations c where c.id=conversation_id and (select auth.uid()) in (c.user_low,c.user_high)));

create table if not exists public.diary_bot_relationships (
 user_id uuid not null references public.diary_bot_profiles(user_id) on delete cascade,
 contact_id uuid not null references public.diary_bot_profiles(user_id) on delete cascade,
 score smallint not null default 50 check (score between 0 and 100),
 interaction_count integer not null default 0 check (interaction_count >= 0),
 updated_at timestamptz not null default now(),
 primary key(user_id,contact_id),
 constraint diary_bot_relationship_not_self check(user_id<>contact_id)
);
alter table public.diary_bot_relationships enable row level security;
grant select,insert,update on public.diary_bot_relationships to authenticated;
create policy "Diary Bot users read their own relationship indicators" on public.diary_bot_relationships for select to authenticated using ((select auth.uid()) in (user_id,contact_id));
create policy "Diary Bot users create their own relationship indicators" on public.diary_bot_relationships for insert to authenticated with check ((select auth.uid())=user_id);
create policy "Diary Bot users update their own relationship indicators" on public.diary_bot_relationships for update to authenticated using ((select auth.uid())=user_id) with check ((select auth.uid())=user_id);

create table if not exists public.diary_bot_admins (
 user_id uuid primary key references public.diary_bot_profiles(user_id) on delete cascade,
 granted_at timestamptz not null default now()
);
alter table public.diary_bot_admins enable row level security;
grant select on public.diary_bot_admins to authenticated;
create policy "Diary Bot admins can see their own admin grant" on public.diary_bot_admins for select to authenticated using ((select auth.uid())=user_id);

create table if not exists public.diary_bot_app_updates (
 id uuid primary key default gen_random_uuid(),
 version_name text not null,
 download_url text not null,
 message text not null default '' check (char_length(message)<=1000),
 published_by uuid not null references public.diary_bot_admins(user_id),
 created_at timestamptz not null default now()
);
alter table public.diary_bot_app_updates enable row level security;
grant select,insert on public.diary_bot_app_updates to authenticated;
create policy "Diary Bot users see published app updates" on public.diary_bot_app_updates for select to authenticated using (true);
create policy "Only Diary Bot admins publish app updates" on public.diary_bot_app_updates for insert to authenticated with check (published_by=(select auth.uid()) and exists(select 1 from public.diary_bot_admins a where a.user_id=(select auth.uid())));

do $$
begin
 if exists(select 1 from pg_publication where pubname='supabase_realtime') then
  if not exists(select 1 from pg_publication_tables where pubname='supabase_realtime' and schemaname='public' and tablename='diary_bot_messages') then alter publication supabase_realtime add table public.diary_bot_messages; end if;
  if not exists(select 1 from pg_publication_tables where pubname='supabase_realtime' and schemaname='public' and tablename='diary_bot_profiles') then alter publication supabase_realtime add table public.diary_bot_profiles; end if;
  if not exists(select 1 from pg_publication_tables where pubname='supabase_realtime' and schemaname='public' and tablename='diary_bot_app_updates') then alter publication supabase_realtime add table public.diary_bot_app_updates; end if;
 end if;
end $$;