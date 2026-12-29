revoke insert on public.diary_bot_registrations from authenticated;
grant insert (user_id,display_name) on public.diary_bot_registrations to authenticated;