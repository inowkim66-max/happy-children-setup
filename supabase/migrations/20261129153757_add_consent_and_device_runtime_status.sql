create unique index if not exists hc_child_devices_family_device_uidx on public.child_devices (family_id, id);

create table if not exists public.consent_records (
  id uuid primary key default gen_random_uuid(),
  family_id uuid not null references public.families(id) on delete cascade,
  device_id text not null references public.child_devices(id) on delete cascade,
  consent_type text not null check (
    consent_type in (
      'GPS_SHARING',
      'BACKGROUND_LOCATION',
      'MICROPHONE_VOICE',
      'SCREEN_CAPTURE',
      'NOTIFICATIONS',
      'ADMIN_SETUP_COMPLETE'
    )
  ),
  consent_granted boolean not null default true,
  consented_by_user_id uuid references public.profiles(id) on delete set null,
  os_permission_verified boolean not null default false,
  granted_at timestamptz not null default now(),
  revoked_at timestamptz,
  updated_at timestamptz not null default now(),
  unique (device_id, consent_type)
);

create index if not exists idx_consent_records_device on public.consent_records(device_id, consent_type);

alter table public.consent_records enable row level security;

create policy "consent_records_member_select" on public.consent_records
  for select to authenticated
  using (public.is_device_member(device_id));

create policy "consent_records_owner_insert" on public.consent_records
  for insert to authenticated
  with check (public.is_device_owner(device_id) and public.is_family_owner(family_id));

create policy "consent_records_owner_update" on public.consent_records
  for update to authenticated
  using (public.is_device_owner(device_id))
  with check (public.is_device_owner(device_id) and public.is_family_owner(family_id));

alter table public.consent_records
  add constraint hc_device_family_fk foreign key (family_id, device_id)
  references public.child_devices (family_id, id) on delete cascade;

revoke all on public.consent_records from anon, public;

grant select, insert, update on public.consent_records to authenticated;

create table if not exists public.device_runtime_status (
  device_id text primary key references public.child_devices(id) on delete cascade,
  family_id uuid not null references public.families(id) on delete cascade,
  connection_status text not null default 'ONLINE' check (
    connection_status in ('ONLINE', 'DISCONNECTED', 'OFFLINE_SYNCING', 'GPS_DISABLED', 'PERMISSION_DENIED')
  ),
  last_connected_at timestamptz not null default now(),
  unsynced_location_count integer not null default 0 check (unsynced_location_count >= 0),
  gps_enabled boolean not null default false,
  location_permission_granted boolean not null default false,
  background_location_granted boolean not null default false,
  mic_permission_granted boolean not null default false,
  notification_permission_granted boolean not null default false,
  media_projection_ready boolean not null default false,
  revoked_permissions jsonb not null default '[]'::jsonb,
  last_sync_error text,
  updated_at timestamptz not null default now()
);

create index if not exists idx_device_runtime_status_family on public.device_runtime_status(family_id, updated_at desc);

alter table public.device_runtime_status enable row level security;

create policy "device_runtime_status_member_select" on public.device_runtime_status
  for select to authenticated
  using (public.is_device_member(device_id));

create policy "device_runtime_status_member_insert" on public.device_runtime_status
  for insert to authenticated
  with check (public.is_device_member(device_id) and public.is_family_member(family_id));

create policy "device_runtime_status_member_update" on public.device_runtime_status
  for update to authenticated
  using (public.is_device_member(device_id))
  with check (public.is_device_member(device_id) and public.is_family_member(family_id));

alter table public.device_runtime_status
  add constraint hc_device_family_fk foreign key (family_id, device_id)
  references public.child_devices (family_id, id) on delete cascade;

revoke all on public.device_runtime_status from anon, public;

grant select, insert, update on public.device_runtime_status to authenticated;
