-- Happy Children V1.3.14: keep daily usage boundary in per-child server settings.
-- Additive: preserve users, devices, quizbooks, usage, coupons, and rewards.
ALTER TABLE public.child_devices
  ADD COLUMN IF NOT EXISTS daily_reset_hour integer NOT NULL DEFAULT 2
    CONSTRAINT hc_child_reset_hour_range CHECK (daily_reset_hour BETWEEN 0 AND 23),
  ADD COLUMN IF NOT EXISTS daily_reset_minute integer NOT NULL DEFAULT 0
    CONSTRAINT hc_child_reset_minute_range CHECK (daily_reset_minute BETWEEN 0 AND 59);
