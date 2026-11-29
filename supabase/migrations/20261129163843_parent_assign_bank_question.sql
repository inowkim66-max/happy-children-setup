create or replace function public.parent_assign_bank_question(target_device text, target_question uuid, request_id uuid)
returns void language plpgsql security invoker set search_path='' as $$
begin
  if not exists (select 1 from public.child_devices d join public.quiz_questions q on q.family_id=d.family_id
    where d.id=target_device and q.id=target_question and public.is_device_owner(d.id)) then
    raise exception 'Question or device unavailable' using errcode='42501';
  end if;
  insert into public.quiz_assignments(assignment_id,device_id,question_id)
  values(request_id::text,target_device,target_question) on conflict (assignment_id) do nothing;
  if not exists (select 1 from public.quiz_assignments where assignment_id=request_id::text and device_id=target_device and question_id=target_question) then
    raise exception 'Assignment conflict';
  end if;
end $$;
revoke all on function public.parent_assign_bank_question(text,uuid,uuid) from public,anon;
grant execute on function public.parent_assign_bank_question(text,uuid,uuid) to authenticated;
