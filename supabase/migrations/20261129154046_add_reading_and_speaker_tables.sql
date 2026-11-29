-- Happy Children (HC) Additive Migration 007:
-- Child Voice Biometric Registration Profiles, Speaker Verification Attempts (with anti-replay/anti-spoof logs),
-- Reading Missions, Reading Submissions, and Anti-Duplicate Reading Reward Transactions.
-- STRICTLY NON-DESTRUCTIVE: preserves all existing tables and rows.
-- DO NOT run remotely from the client; apply via Supabase SQL Editor after 001-006.

-- 1. Child Voice Profiles & Privacy Retention Controls (private biometric metadata)
create table if not exists public.child_voice_profiles (
  profile_id text primary key,
  family_id uuid not null references public.families(id) on delete cascade,
  device_id text not null references public.child_devices(id) on delete cascade,
  child_name text not null,
  consent_granted boolean not null default false,
  consent_granted_at timestamptz,
  consent_revoked_at timestamptz,
  retention_days integer not null default 90 check (retention_days between 7 and 365),
  enrolled_phrase_count integer not null default 0 check (enrolled_phrase_count >= 0),
  phrase_storage_paths jsonb not null default '[]'::jsonb,
  noise_check_passed boolean not null default false,
  avg_snr_db real not null default 0,
  speaker_engine_id text not null default 'UNCONNECTED',
  remote_template_ref text,
  enrollment_status text not null default 'NOT_ENROLLED' check (
    enrollment_status in (
      'NOT_ENROLLED',
      'SAMPLES_COLLECTED_ENGINE_PENDING',
      'ENROLLED',
      'CONSENT_REVOKED',
      'DELETED'
    )
  ),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  deleted_at timestamptz
);

-- 2. Speaker Verification Attempts (live challenge phrase + single-use nonce + anti-replay sha256 + parent review)
create table if not exists public.speaker_verification_attempts (
  attempt_id text primary key,
  profile_id text not null references public.child_voice_profiles(profile_id) on delete cascade,
  family_id uuid not null references public.families(id) on delete cascade,
  device_id text not null references public.child_devices(id) on delete cascade,
  child_name text not null,
  mission_id text,
  challenge_sentence text not null,
  challenge_nonce text not null unique,
  audio_storage_path text,
  audio_sha256 text not null,
  snr_db real not null default 0,
  anti_spoof_flags text not null default 'NONE',
  status text not null check (
    status in (
      'SERVICE_UNCONNECTED',
      'VERIFIED',
      'FAILED_MISMATCH',
      'FAILED_QUALITY',
      'SPOOF_REJECTED',
      'NETWORK_ERROR'
    )
  ),
  confidence_score real,
  engine_message text not null default '',
  parent_reviewed boolean not null default false,
  parent_review_note text not null default '',
  created_at timestamptz not null default now()
);

-- 3. Parent-Managed Reading Missions
create table if not exists public.reading_missions (
  mission_id text primary key,
  family_id uuid not null references public.families(id) on delete cascade,
  device_id text not null references public.child_devices(id) on delete cascade,
  child_name text not null,
  title text not null,
  passage_text text not null,
  pass_threshold_percent integer not null default 75 check (pass_threshold_percent between 40 and 100),
  reward_minutes integer not null default 30 check (reward_minutes between 5 and 180),
  daily_reward_limit_count integer not null default 2 check (daily_reward_limit_count between 1 and 20),
  is_active boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 4. Reading Mission Submissions & Gemini Server-Side Speech Analysis Results
create table if not exists public.reading_submissions (
  submission_id text primary key,
  mission_id text not null references public.reading_missions(mission_id) on delete cascade,
  family_id uuid not null references public.families(id) on delete cascade,
  device_id text not null references public.child_devices(id) on delete cascade,
  child_name text not null,
  speaker_attempt_id text not null references public.speaker_verification_attempts(attempt_id) on delete restrict,
  speaker_verified boolean not null default false,
  audio_bucket text not null default 'hc-reading-audio',
  audio_storage_path text,
  recognized_transcript text not null default '',
  similarity_percent integer not null default 0 check (similarity_percent between 0 and 100),
  omitted_words jsonb not null default '[]'::jsonb,
  repeated_words jsonb not null default '[]'::jsonb,
  uncertain_notes text not null default '',
  passed boolean not null default false,
  analysis_status text not null default 'ANALYZING' check (
    analysis_status in ('RECORDING', 'ANALYZING', 'PASSED', 'FAILED', 'NETWORK_ERROR', 'SERVICE_ERROR')
  ),
  feedback_ko text not null default '',
  reward_minutes_granted integer not null default 0 check (reward_minutes_granted >= 0),
  reward_granted boolean not null default false,
  granted_date_key date,
  created_at timestamptz not null default now()
);

-- 5. Anti-Duplicate Server-Enforced Reading Mission Reward Ledger
create table if not exists public.reading_reward_transactions (
  transaction_id text primary key,
  submission_id text not null unique references public.reading_submissions(submission_id) on delete cascade,
  mission_id text not null references public.reading_missions(mission_id) on delete cascade,
  family_id uuid not null references public.families(id) on delete cascade,
  device_id text not null references public.child_devices(id) on delete cascade,
  child_name text not null,
  reward_minutes integer not null check (reward_minutes > 0),
  granted_date_key date not null,
  policy_apply_status text not null default 'SYNCED_CLOUD',
  created_at timestamptz not null default now()
);

create index if not exists idx_child_voice_profiles_device on public.child_voice_profiles(device_id, child_name);
create index if not exists idx_speaker_attempts_device_time on public.speaker_verification_attempts(device_id, created_at desc);
create index if not exists idx_speaker_attempts_sha on public.speaker_verification_attempts(device_id, audio_sha256);
create index if not exists idx_reading_missions_device_active on public.reading_missions(device_id, is_active, updated_at desc);
create index if not exists idx_reading_submissions_device_date on public.reading_submissions(device_id, granted_date_key, created_at desc);
create index if not exists idx_reading_reward_tx_device_date on public.reading_reward_transactions(device_id, granted_date_key);


alter table public.child_voice_profiles enable row level security;
revoke all on public.child_voice_profiles from public, anon, authenticated;
alter table public.child_voice_profiles add constraint hc_device_family_fk foreign key (family_id,device_id) references public.child_devices(family_id,id) on delete cascade;
grant select on public.child_voice_profiles to authenticated;
create policy child_voice_profiles_family_read on public.child_voice_profiles for select to authenticated using(public.is_device_member(device_id));

alter table public.speaker_verification_attempts enable row level security;
revoke all on public.speaker_verification_attempts from public, anon, authenticated;
alter table public.speaker_verification_attempts add constraint hc_device_family_fk foreign key (family_id,device_id) references public.child_devices(family_id,id) on delete cascade;
grant select on public.speaker_verification_attempts to authenticated;
create policy speaker_verification_attempts_family_read on public.speaker_verification_attempts for select to authenticated using(public.is_device_member(device_id));

alter table public.reading_missions enable row level security;
revoke all on public.reading_missions from public, anon, authenticated;
alter table public.reading_missions add constraint hc_device_family_fk foreign key (family_id,device_id) references public.child_devices(family_id,id) on delete cascade;
grant select on public.reading_missions to authenticated;
create policy reading_missions_family_read on public.reading_missions for select to authenticated using(public.is_device_member(device_id));
grant insert, update, delete on public.reading_missions to authenticated;
create policy reading_missions_owner_manage on public.reading_missions for all to authenticated using(public.is_device_owner(device_id)) with check(public.is_device_owner(device_id));

alter table public.reading_submissions enable row level security;
revoke all on public.reading_submissions from public, anon, authenticated;
alter table public.reading_submissions add constraint hc_device_family_fk foreign key (family_id,device_id) references public.child_devices(family_id,id) on delete cascade;
grant select on public.reading_submissions to authenticated;
create policy reading_submissions_family_read on public.reading_submissions for select to authenticated using(public.is_device_member(device_id));

alter table public.reading_reward_transactions enable row level security;
revoke all on public.reading_reward_transactions from public, anon, authenticated;
alter table public.reading_reward_transactions add constraint hc_device_family_fk foreign key (family_id,device_id) references public.child_devices(family_id,id) on delete cascade;
grant select on public.reading_reward_transactions to authenticated;
create policy reading_reward_transactions_family_read on public.reading_reward_transactions for select to authenticated using(public.is_device_member(device_id));
