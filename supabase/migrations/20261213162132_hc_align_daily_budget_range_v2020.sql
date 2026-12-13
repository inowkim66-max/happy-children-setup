-- Match the application's existing 1..1440 minute daily budget range.
-- Applied to production via migration hc_align_daily_budget_range_v2020.
ALTER TABLE public.child_devices
  DROP CONSTRAINT child_devices_weekday_limit_minutes_check,
  DROP CONSTRAINT child_devices_weekend_limit_minutes_check,
  ADD CONSTRAINT child_devices_weekday_limit_minutes_check CHECK (weekday_limit_minutes BETWEEN 1 AND 1440),
  ADD CONSTRAINT child_devices_weekend_limit_minutes_check CHECK (weekend_limit_minutes BETWEEN 1 AND 1440);
