-- Backwards-compatible addition: 0 minutes means no separate Shorts daily limit.
alter table public.hc_content_filters
  add column if not exists shorts_limit_minutes integer not null default 0
  check (shorts_limit_minutes between 0 and 120);
