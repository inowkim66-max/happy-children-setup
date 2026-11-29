create or replace function public.parent_save_quiz(target_device text, question_key uuid, question_title text, question_prompt text, kind text, answer text, choices jsonb, minutes integer, send_now boolean)
returns void language plpgsql security invoker set search_path='' as $$
declare fid uuid;
begin
 select family_id into strict fid from public.child_devices where id=target_device and public.is_device_owner(id);
 if nullif(trim(question_title),'') is null or nullif(trim(question_prompt),'') is null or nullif(trim(answer),'') is null or minutes not between 1 and 60 or jsonb_typeof(choices) <> 'array' then raise exception 'Invalid question'; end if;
 if kind='MULTIPLE_CHOICE' and (jsonb_array_length(choices)<2 or not choices ? answer) then raise exception 'Invalid choices'; end if;
 if kind='OX' and answer not in ('O','X') then raise exception 'Invalid answer'; end if;
 insert into public.quiz_questions(id,family_id,title,prompt,question_type,correct_answer,options,reward_minutes)
 values(question_key,fid,question_title,question_prompt,kind,answer,choices,minutes) on conflict(id) do nothing;
 if not exists(select 1 from public.quiz_questions where id=question_key and family_id=fid and title=question_title and prompt=question_prompt and question_type=kind and correct_answer=answer and options=choices and reward_minutes=minutes) then raise exception 'Question conflict'; end if;
 if send_now then perform public.parent_assign_bank_question(target_device,question_key,question_key); end if;
end $$;
revoke all on function public.parent_save_quiz(text,uuid,text,text,text,text,jsonb,integer,boolean) from public,anon;
grant execute on function public.parent_save_quiz(text,uuid,text,text,text,text,jsonb,integer,boolean) to authenticated;