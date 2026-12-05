-- Alert rows are an audit log. A parent can only acknowledge them (seen_at).
revoke update on public.hc_safe_zone_alerts from authenticated;
grant update (seen_at) on public.hc_safe_zone_alerts to authenticated;
