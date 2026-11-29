create table if not exists public.voice_messages (
  id uuid primary key default gen_random_uuid(),
  client_message_id text not null unique,
  family_id uuid not null references public.families(id) on delete cascade,
  device_id text not null references public.child_devices(id) on delete cascade,
  sender_user_id uuid references public.profiles(id) on delete set null,
  sender_name text not null default '부모님',
  storage_bucket text not null default 'hc-voice-messages',
  storage_path text not null,
  duration_seconds integer not null check (duration_seconds between 1 and 300),
  max_duration_seconds integer not null default 300 check (max_duration_seconds between 60 and 300),
  mime_type text not null default 'audio/mp4',
  status text not null default 'PENDING_SEND' check (
    status in (
      'PENDING_SEND',
      'SENT',
      'RECEIVED_BY_CHILD',
      'PLAYING',
      'PLAYED',
      'CONFIRMED',
      'OFFLINE',
      'FAILED'
    )
  ),
  require_mandatory_confirm boolean not null default true,
  emergency_call_always_enabled boolean not null default true,
  retry_count integer not null default 0 check (retry_count >= 0),
  last_error text,
  created_at timestamptz not null default now(),
  received_at timestamptz,
  played_at timestamptz,
  confirmed_at timestamptz,
  deleted_at timestamptz
);

create index if not exists idx_voice_messages_device_status on public.voice_messages(device_id, status, created_at desc);

alter table public.voice_messages enable row level security;

create policy "voice_messages_member_select" on public.voice_messages
  for select to authenticated
  using (public.is_device_member(device_id));

create policy "voice_messages_owner_insert" on public.voice_messages
  for insert to authenticated
  with check (
    public.is_device_owner(device_id)
    and public.is_family_owner(family_id)
    and status in ('PENDING_SEND', 'SENT', 'OFFLINE')
    and confirmed_at is null
  );

create policy "voice_messages_member_update" on public.voice_messages
  for update to authenticated
  using (public.is_device_member(device_id))
  with check (public.is_device_member(device_id));

create policy "voice_messages_owner_delete" on public.voice_messages
  for delete to authenticated
  using (public.is_device_owner(device_id));

alter table public.voice_messages
  add constraint hc_device_family_fk foreign key (family_id, device_id)
  references public.child_devices (family_id, id) on delete cascade;

revoke all on public.voice_messages from anon, public;

grant select, insert, update, delete on public.voice_messages to authenticated;

create table if not exists public.screen_captures (
  id uuid primary key default gen_random_uuid(),
  request_id text not null unique,
  family_id uuid not null references public.families(id) on delete cascade,
  device_id text not null references public.child_devices(id) on delete cascade,
  requested_by_user_id uuid references public.profiles(id) on delete set null,
  status text not null default 'REQUESTED' check (
    status in (
      'REQUESTED',
      'USER_CONSENT_REQUIRED',
      'CAPTURING',
      'CAPTURED',
      'UPLOADED',
      'DENIED',
      'FAILED',
      'DELETED'
    )
  ),
  storage_bucket text not null default 'hc-screen-captures',
  storage_path text,
  width_px integer check (width_px is null or width_px > 0),
  height_px integer check (height_px is null or height_px > 0),
  file_size_bytes bigint check (file_size_bytes is null or file_size_bytes >= 0),
  os_consent_granted boolean not null default false,
  error_message text,
  requested_at timestamptz not null default now(),
  captured_at timestamptz,
  deleted_at timestamptz
);

create index if not exists idx_screen_captures_device_time on public.screen_captures(device_id, requested_at desc);

alter table public.screen_captures enable row level security;

create policy "screen_captures_member_select" on public.screen_captures
  for select to authenticated
  using (public.is_device_member(device_id));

create policy "screen_captures_owner_insert" on public.screen_captures
  for insert to authenticated
  with check (public.is_device_owner(device_id) and public.is_family_owner(family_id));

create policy "screen_captures_member_update" on public.screen_captures
  for update to authenticated
  using (public.is_device_member(device_id))
  with check (public.is_device_member(device_id));

create policy "screen_captures_owner_delete" on public.screen_captures
  for delete to authenticated
  using (public.is_device_owner(device_id));

alter table public.screen_captures
  add constraint hc_device_family_fk foreign key (family_id, device_id)
  references public.child_devices (family_id, id) on delete cascade;

revoke all on public.screen_captures from anon, public;

grant select, insert, update, delete on public.screen_captures to authenticated;

create or replace function public.enforce_voice_message_confirmation_flow()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  if new.duration_seconds > new.max_duration_seconds then
    raise exception 'Voice message duration cannot exceed max_duration_seconds (%s)', new.max_duration_seconds
      using errcode = '22023';
  end if;

  if new.status = 'CONFIRMED' then
    if new.played_at is null then
      raise exception 'Voice message cannot be marked CONFIRMED before playback completes'
        using errcode = '42501';
    end if;
    if tg_op = 'UPDATE' and old.status not in ('PLAYED', 'CONFIRMED') then
      raise exception 'Voice message must transition through PLAYED before CONFIRMED'
        using errcode = '42501';
    end if;
    new.confirmed_at := coalesce(new.confirmed_at, now());
  end if;

  if new.status = 'PLAYED' then
    new.played_at := coalesce(new.played_at, now());
  end if;

  if new.status = 'RECEIVED_BY_CHILD' then
    new.received_at := coalesce(new.received_at, now());
  end if;

  return new;
end;
$$;

revoke all on function public.enforce_voice_message_confirmation_flow() from public, anon, authenticated;

drop trigger if exists trg_enforce_voice_message_confirmation_flow on public.voice_messages;
create trigger trg_enforce_voice_message_confirmation_flow
  before insert or update on public.voice_messages
  for each row
  execute function public.enforce_voice_message_confirmation_flow();

create or replace function public.child_ack_voice_message(
  target_client_message_id text,
  ack_event text
)
returns text
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_row public.voice_messages%rowtype;
  v_clean_event text;
begin
  if auth.uid() is null then
    raise exception 'Authentication required' using errcode = '42501';
  end if;

  v_clean_event := upper(pg_catalog.btrim(coalesce(ack_event, '')));

  select * into v_row
  from public.voice_messages vm
  where vm.client_message_id = target_client_message_id
    and vm.deleted_at is null and public.is_device_member(vm.device_id)
  for update;

  if not found then
    raise exception 'Voice message not found' using errcode = 'P0002';
  end if;

  if not public.is_device_member(v_row.device_id) then
    raise exception 'Access denied to voice message' using errcode = '42501';
  end if;

  if v_clean_event = 'RECEIVED' then
    update public.voice_messages
    set status = case when status in ('PLAYED', 'CONFIRMED') then status else 'RECEIVED_BY_CHILD' end,
        received_at = coalesce(received_at, now())
    where id = v_row.id;
    return 'RECEIVED_BY_CHILD';
  elsif v_clean_event = 'PLAYING' then
    update public.voice_messages
    set status = case when status in ('PLAYED', 'CONFIRMED') then status else 'PLAYING' end,
        received_at = coalesce(received_at, now())
    where id = v_row.id;
    return 'PLAYING';
  elsif v_clean_event = 'PLAYED' then
    update public.voice_messages
    set status = case when status = 'CONFIRMED' then 'CONFIRMED' else 'PLAYED' end,
        received_at = coalesce(received_at, now()),
        played_at = coalesce(played_at, now())
    where id = v_row.id;
    return 'PLAYED';
  elsif v_clean_event = 'CONFIRMED' then
    if v_row.played_at is null and v_row.status not in ('PLAYED', 'CONFIRMED') then
      raise exception 'Playback completion required before confirmation' using errcode = '42501';
    end if;
    update public.voice_messages
    set status = 'CONFIRMED',
        played_at = coalesce(played_at, now()),
        confirmed_at = coalesce(confirmed_at, now())
    where id = v_row.id;
    return 'CONFIRMED';
  else
    raise exception 'Unsupported ack_event: %', v_clean_event using errcode = '22023';
  end if;
end;
$$;

revoke all on function public.child_ack_voice_message(text, text) from public, anon;
grant execute on function public.child_ack_voice_message(text, text) to authenticated;



insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values (
  'hc-voice-messages',
  'hc-voice-messages',
  false,
  15728640,
  array['audio/mp4', 'audio/m4a', 'audio/aac', 'audio/mpeg']
)
on conflict (id) do update
  set public = false,
      file_size_limit = excluded.file_size_limit,
      allowed_mime_types = excluded.allowed_mime_types;

insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values (
  'hc-screen-captures',
  'hc-screen-captures',
  false,
  10485760,
  array['image/png', 'image/jpeg']
)
on conflict (id) do update
  set public = false,
      file_size_limit = excluded.file_size_limit,
      allowed_mime_types = excluded.allowed_mime_types;

drop policy if exists "hc_private_storage_family_select" on storage.objects;
drop policy if exists "hc_private_storage_family_insert" on storage.objects;
drop policy if exists "hc_private_storage_family_delete" on storage.objects;

create policy "hc_private_storage_family_select" on storage.objects
  for select to authenticated
  using (
    bucket_id in ('hc-voice-messages', 'hc-screen-captures')
    and exists (
      select 1 from public.child_devices d
      where d.id = (storage.foldername(name))[2]
        and d.family_id::text = (storage.foldername(name))[1]
    )
    and public.is_device_member((storage.foldername(name))[2])
  );

create policy "hc_private_storage_family_insert" on storage.objects
  for insert to authenticated
  with check (
    bucket_id in ('hc-voice-messages', 'hc-screen-captures')
    and exists (
      select 1 from public.child_devices d
      where d.id = (storage.foldername(name))[2]
        and d.family_id::text = (storage.foldername(name))[1]
    )
    and case when bucket_id = 'hc-voice-messages'
      then public.is_device_owner((storage.foldername(name))[2])
      else public.is_device_member((storage.foldername(name))[2]) end
  );

create policy "hc_private_storage_family_delete" on storage.objects
  for delete to authenticated
  using (
    bucket_id in ('hc-voice-messages', 'hc-screen-captures')
    and exists (
      select 1 from public.child_devices d
      where d.id = (storage.foldername(name))[2]
        and d.family_id::text = (storage.foldername(name))[1]
    )
    and public.is_device_owner((storage.foldername(name))[2])
  );

alter table public.voice_messages add constraint hc_storage_device_scope check (
  storage_bucket = 'hc-voice-messages' and (
    storage_path is null or (
      split_part(storage_path, '/', 1) = family_id::text
      and split_part(storage_path, '/', 2) = device_id
      and split_part(storage_path, '/', 3) <> ''
    )
  )
);

alter table public.screen_captures add constraint hc_storage_device_scope check (
  storage_bucket = 'hc-screen-captures' and (
    storage_path is null or (
      split_part(storage_path, '/', 1) = family_id::text
      and split_part(storage_path, '/', 2) = device_id
      and split_part(storage_path, '/', 3) <> ''
    )
  )
);

create policy hc_private_storage_media_update on storage.objects
  for update to authenticated
  using (bucket_id in ('hc-voice-messages', 'hc-screen-captures') and exists (
    select 1 from public.child_devices d
    where d.id = (storage.foldername(name))[2]
      and d.family_id::text = (storage.foldername(name))[1]
      and case when bucket_id = 'hc-voice-messages' then public.is_device_owner(d.id)
               else public.is_device_member(d.id) end
  ))
  with check (bucket_id in ('hc-voice-messages', 'hc-screen-captures') and exists (
    select 1 from public.child_devices d
    where d.id = (storage.foldername(name))[2]
      and d.family_id::text = (storage.foldername(name))[1]
      and case when bucket_id = 'hc-voice-messages' then public.is_device_owner(d.id)
               else public.is_device_member(d.id) end
  ));

alter table public.screen_captures add constraint hc_uploaded_capture_consent
  check (status <> 'UPLOADED' or (os_consent_granted and storage_path is not null));
