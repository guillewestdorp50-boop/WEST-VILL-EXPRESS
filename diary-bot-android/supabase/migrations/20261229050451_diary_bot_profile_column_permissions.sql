revoke insert,update on public.diary_bot_profiles from authenticated;
grant insert (user_id,display_name) on public.diary_bot_profiles to authenticated;
grant update (display_name,avatar_url,bio,last_seen_at,updated_at) on public.diary_bot_profiles to authenticated;