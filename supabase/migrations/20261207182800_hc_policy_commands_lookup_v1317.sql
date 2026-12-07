set local lock_timeout = '2s';
create index if not exists idx_hc_policy_commands_device_status_created on public.policy_commands (device_id, status, created_at);
create index if not exists idx_hc_policy_commands_device_created on public.policy_commands (device_id, created_at desc);
