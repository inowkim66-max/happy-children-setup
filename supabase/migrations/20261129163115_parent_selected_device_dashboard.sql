create or replace function public.parent_device_dashboard(target_device_id text)
returns jsonb language sql stable security invoker set search_path = '' as $$
  select jsonb_build_object(
    'device_id', d.id, 'child_name', d.child_name, 'device_name', d.device_name,
    'last_seen_at', d.last_seen_at, 'weekday_limit_minutes', d.weekday_limit_minutes,
    'weekend_limit_minutes', d.weekend_limit_minutes,
    'location_sharing_enabled', d.location_sharing_enabled,
    'runtime', (select jsonb_build_object('connection_status',r.connection_status,'updated_at',r.updated_at)
                from public.device_runtime_status r where r.device_id=d.id),
    'latest_location_at', (select max(l.recorded_at) from public.location_updates l where l.device_id=d.id)
  ) from public.child_devices d
  where d.id = target_device_id and public.is_device_member(d.id)
$$;
revoke all on function public.parent_device_dashboard(text) from public, anon;
grant execute on function public.parent_device_dashboard(text) to authenticated;
