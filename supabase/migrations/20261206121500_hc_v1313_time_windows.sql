-- Happy Children V1.3.13: per-device school/study/sleep time windows.
-- Additive migration; preserves child_devices, usage policies, coupons and quiz history.
create table if not exists public.hc_time_windows (
    id uuid primary key,
    family_id uuid not null references public.families(id) on delete cascade,
    device_id text not null references public.child_devices(id) on delete cascade,
    title text not null check (length(btrim(title)) between 1 and 80),
    start_minute integer not null check (start_minute between 0 and 1439),
    end_minute integer not null check (end_minute between 0 and 1439),
    weekdays integer[] not null default array[1,2,3,4,5,6,7],
    enabled boolean not null default true,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    constraint hc_tw_nonempty_range check (start_minute <> end_minute),
    constraint hc_tw_valid_days check (array_length(weekdays,1) between 1 and 7 and weekdays <@ array[1,2,3,4,5,6,7]::integer[])
);
create index if not exists hc_time_windows_device_idx on public.hc_time_windows(device_id);
alter table public.hc_time_windows enable row level security;
revoke all on public.hc_time_windows from anon;
grant select, insert, update, delete on public.hc_time_windows to authenticated;
drop policy if exists hc_tw_member_select on public.hc_time_windows;
create policy hc_tw_member_select on public.hc_time_windows for select to authenticated using (public.is_device_member(device_id));
drop policy if exists hc_tw_owner_insert on public.hc_time_windows;
create policy hc_tw_owner_insert on public.hc_time_windows for insert to authenticated
with check (public.is_device_owner(device_id) and family_id = (select cd.family_id from public.child_devices cd where cd.id = device_id));
drop policy if exists hc_tw_owner_update on public.hc_time_windows;
create policy hc_tw_owner_update on public.hc_time_windows for update to authenticated
using (public.is_device_owner(device_id))
with check (public.is_device_owner(device_id) and family_id = (select cd.family_id from public.child_devices cd where cd.id = device_id));
drop policy if exists hc_tw_owner_delete on public.hc_time_windows;
create policy hc_tw_owner_delete on public.hc_time_windows for delete to authenticated using (public.is_device_owner(device_id));