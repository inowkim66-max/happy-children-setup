create or replace function public.revoke_child_voice_biometrics(target_profile_id text)
returns void
language plpgsql
security definer
set search_path = ''
as $$
begin
  if auth.uid() is null then
    raise exception 'Authentication required' using errcode = '42501';
  end if;

  -- Preserve references so the storage and verification services can delete their files.
  update public.child_voice_profiles
  set consent_granted = false,
      consent_revoked_at = coalesce(consent_revoked_at, now()),
      enrollment_status = 'CONSENT_REVOKED',
      updated_at = now()
  where profile_id = target_profile_id
    and deleted_at is null
    and consent_revoked_at is null
    and public.is_device_owner(device_id);
end;
$$;

revoke all on function public.revoke_child_voice_biometrics(text) from public, anon;
grant execute on function public.revoke_child_voice_biometrics(text) to authenticated;
