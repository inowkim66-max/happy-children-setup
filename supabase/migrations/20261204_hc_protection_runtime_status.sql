-- HC V1.2.9: device-reported Android protection status; NULL means unreported.
-- Existing family/device RLS and data are unchanged. No pairing secrets.
alter table public.device_runtime_status
 add column if not exists device_owner_granted boolean,
 add column if not exists lock_task_permitted boolean,
 add column if not exists lock_task_running boolean,
 add column if not exists protection_checked_at timestamptz,
 add column if not exists protection_status_code text;
