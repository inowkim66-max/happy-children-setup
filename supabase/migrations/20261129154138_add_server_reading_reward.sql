create unique index hc_reading_verified_attempt_once on public.reading_submissions(speaker_attempt_id) where speaker_verified;
create or replace function public.claim_reading_mission_reward(
  target_submission_id text,
  daily_max_count integer default 2,
  daily_max_minutes integer default 60
)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_sub public.reading_submissions%rowtype;
  v_attempt public.speaker_verification_attempts%rowtype;
  v_mission public.reading_missions%rowtype;
  v_today date := (now() at time zone 'Asia/Seoul')::date;
  v_used_count integer := 0;
  v_used_minutes integer := 0;
  v_remaining_minutes integer := 0;
  v_grant_minutes integer := 0;
  v_tx_id text;
begin
  if auth.uid() is null and coalesce(auth.role(), '') <> 'service_role' then
    raise exception 'Authentication required' using errcode = '42501';
  end if;

  select * into v_sub
  from public.reading_submissions rs
  where rs.submission_id = target_submission_id
  for update;

  if not found then
    return jsonb_build_object('granted', false, 'reason', 'SUBMISSION_NOT_FOUND', 'earnedMinutes', 0);
  end if;

  if coalesce(auth.role(), '') <> 'service_role' and not public.is_device_member(v_sub.device_id) then
    raise exception 'Access denied to device' using errcode = '42501';
  end if;

  if v_sub.reward_granted then
    return jsonb_build_object('granted', false, 'alreadyClaimed', true, 'reason', 'DUPLICATE_REWARD_BLOCKED', 'earnedMinutes', 0);
  end if;

  select sva.* into v_attempt
  from public.speaker_verification_attempts sva
  join public.child_voice_profiles cvp on cvp.profile_id = sva.profile_id
  where sva.attempt_id = v_sub.speaker_attempt_id
    and sva.family_id = v_sub.family_id and sva.device_id = v_sub.device_id
    and sva.mission_id = v_sub.mission_id
    and sva.child_name = v_sub.child_name and cvp.child_name = v_sub.child_name
    and cvp.family_id = sva.family_id and cvp.device_id = sva.device_id
    and cvp.consent_granted and cvp.consent_revoked_at is null
    and cvp.deleted_at is null and cvp.enrollment_status = 'ENROLLED'
  for share of cvp, sva;

  if not found or v_attempt.status <> 'VERIFIED' or not v_sub.speaker_verified then
    return jsonb_build_object('granted', false, 'reason', 'SPEAKER_NOT_VERIFIED', 'earnedMinutes', 0);
  end if;

  if not v_sub.passed or v_sub.analysis_status <> 'PASSED' then
    return jsonb_build_object('granted', false, 'reason', 'READING_NOT_PASSED', 'earnedMinutes', 0);
  end if;

  select * into v_mission
  from public.reading_missions rm
  where rm.mission_id = v_sub.mission_id
    and rm.family_id = v_sub.family_id and rm.device_id = v_sub.device_id;

  if not found or not v_mission.is_active then
    return jsonb_build_object('granted', false, 'reason', 'MISSION_INACTIVE', 'earnedMinutes', 0);
  end if;

  perform pg_catalog.pg_advisory_xact_lock(
    pg_catalog.hashtextextended('hc-reading-reward:' || v_sub.device_id || ':' || v_today::text, 0)
  );
  select count(*), coalesce(sum(reward_minutes), 0)
  into v_used_count, v_used_minutes
  from public.reading_reward_transactions rrt
  where rrt.device_id = v_sub.device_id
    and rrt.granted_date_key = v_today;

  if v_used_count >= v_mission.daily_reward_limit_count then
    return jsonb_build_object('granted', false, 'cappedByDailyLimit', true, 'reason', 'DAILY_COUNT_LIMIT_REACHED', 'earnedMinutes', 0);
  end if;

  v_remaining_minutes := greatest(0, least(360, greatest(5, coalesce(daily_max_minutes,60))) - v_used_minutes);
  v_grant_minutes := least(v_mission.reward_minutes, v_remaining_minutes);
  if v_grant_minutes <= 0 then
    return jsonb_build_object('granted', false, 'cappedByDailyLimit', true, 'reason', 'DAILY_MINUTE_LIMIT_REACHED', 'earnedMinutes', 0);
  end if;

  v_tx_id := gen_random_uuid()::text;
  insert into public.reading_reward_transactions (
    transaction_id,
    submission_id,
    mission_id,
    family_id,
    device_id,
    child_name,
    reward_minutes,
    granted_date_key,
    policy_apply_status
  ) values (
    v_tx_id,
    v_sub.submission_id,
    v_sub.mission_id,
    v_sub.family_id,
    v_sub.device_id,
    v_sub.child_name,
    v_grant_minutes,
    v_today,
    'SYNCED_CLOUD'
  )
  on conflict (submission_id) do nothing;

  if not found then
    return jsonb_build_object('granted', false, 'alreadyClaimed', true, 'reason', 'DUPLICATE_REWARD_BLOCKED', 'earnedMinutes', 0);
  end if;

  update public.reading_submissions
  set reward_granted = true,
      reward_minutes_granted = v_grant_minutes,
      granted_date_key = v_today
  where submission_id = v_sub.submission_id;

  return jsonb_build_object(
    'granted', true,
    'alreadyClaimed', false,
    'cappedByDailyLimit', (v_grant_minutes < v_mission.reward_minutes),
    'transactionId', v_tx_id,
    'earnedMinutes', v_grant_minutes
  );
end;
$$;

revoke all on function public.claim_reading_mission_reward(text, integer, integer) from public, anon;
revoke execute on function public.claim_reading_mission_reward(text, integer, integer) from authenticated;
grant execute on function public.claim_reading_mission_reward(text, integer, integer) to service_role;

