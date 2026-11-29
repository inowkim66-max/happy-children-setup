alter table public.location_updates
  add column if not exists record_uuid text,
  add column if not exists sync_source text not null default 'REALTIME'
    check (sync_source in ('REALTIME', 'OFFLINE_CACHED', 'MANUAL_REFRESH')),
  add column if not exists recorded_offline boolean not null default false;

-- PostgREST on_conflict=record_uuid needs a non-partial unique index.
-- PostgreSQL still allows multiple NULLs for older clients.
create unique index if not exists location_updates_record_uuid_key
  on public.location_updates (record_uuid);
