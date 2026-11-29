'use strict';
const $=id=>document.getElementById(id);let session=null,selected=null,epoch=0;const cfg=window.HC_CONFIG||{};
const tabs=[['사용시간','usage_events','usage_date,package_name,used_minutes'],['앱 목록','app_inventory','app_name,package_name,updated_at'],['앱 제한','usage_policies','package_name,is_allowed,daily_limit_minutes,policy_status'],['알림','notifications','type,message,status,created_at'],['학습','quiz_assignments','question_id,status,earned_minutes'],['보상','reward_transactions','question_title,reward_minutes,granted_date_key']];
function message(s=''){$('message').textContent=s}function page(p){for(const id of ['login','children','dashboard'])$(id).hidden=id!==p;message()}
function config(){const u=new URL(cfg.url);if(u.protocol!=='https:'||u.username||u.password||u.search||u.hash||u.pathname!=='/')throw Error('Supabase HTTPS 프로젝트 URL을 config.js에 설정하세요.');const k=cfg.publicKey||'';if(!k||k.startsWith('sb_secret_'))throw Error('공개 anon 또는 publishable 키만 설정하세요.');if(k.includes('.')){let role;try{role=JSON.parse(atob(k.split('.')[1].replace(/-/g,'+').replace(/_/g,'/'))).role}catch{}if(role!=='anon')throw Error('anon 공개 키만 허용합니다.')}else if(!k.startsWith('sb_publishable_'))throw Error('공개 키 형식을 확인하세요.');return u.origin}
async function api(path,opts={}){const res=await fetch(config()+path,{...opts,headers:{apikey:cfg.publicKey,Authorization:'Bearer '+(session?.access_token||cfg.publicKey),'Content-Type':'application/json',...opts.headers}});const data=await res.json().catch(()=>null);if(!res.ok)throw Error(data?.message||data?.msg||data?.error_description||'서버 요청 실패 ('+res.status+')');return data}
function query(table,params){return api('/rest/v1/'+table+'?'+new URLSearchParams(params))}
async function devices(){const stamp=++epoch;const rows=await query('child_devices',{select:'id,family_id,child_name,device_name,last_seen_at,location_sharing_enabled',order:'child_name.asc'});if(stamp!==epoch||!session)return;page('children');$('deviceList').replaceChildren();for(const d of rows){const b=document.createElement('button');b.className='device';b.textContent=d.child_name+' · '+d.device_name;b.onclick=()=>openDevice(d);$('deviceList').append(b)}if(!rows.length)$('deviceList').textContent='등록된 기기가 없습니다.'; const families=await query('families',{select:'id',limit:'1'}); if(stamp===epoch&&session)$('familySetup').hidden=families.length>0;}
function sectionButton(parent, label, action) {
  const button=document.createElement('button');
  button.type='button';
  button.textContent=label;
  button.onclick=action;
  parent.append(button);
  return button;
}
function openDevice(d) {
  selected=d;
  ++epoch;
  page('dashboard');
  $('childTitle').textContent=d.child_name+'의 스마트폰';
  $('deviceInfo').textContent=d.device_name+' · 마지막 기록: '+(d.last_seen_at||'없음');
  $('tabs').replaceChildren();
  const groups=[
    ['최근 활동 알림',[[tabs[3][0],()=>load(tabs[3])]]],
    ['오늘 사용 시간 현황',[[tabs[0][0],()=>load(tabs[0])],['사용시간 설정',showLimits]]],
    ['학습 문제 · 보상 관리',[['문제 출제',showQuiz],['문제 은행·출제·미리보기',showQuiz],[tabs[4][0],()=>load(tabs[4])],[tabs[5][0],()=>load(tabs[5])]]],
    ['설치된 앱',[[tabs[1][0],()=>load(tabs[1])],[tabs[2][0],()=>load(tabs[2])]]],
    ['GPS 위치',[['GPS 위치',showGps]]]
  ];
  for(const [title,actions] of groups){
    const card=document.createElement('section');
    card.className='card';
    card.style.flex='1 1 240px';
    const heading=document.createElement('h2');
    heading.textContent=title;
    card.append(heading);
    for(const [label,action] of actions) sectionButton(card,label,action);
    $('tabs').append(card);
  }
  load(tabs[3]);
}
async function showQuiz() {
  const device=selected, stamp=++epoch, panel=$('records');
  $('panelTitle').textContent='학습 문제 · 보상 관리';
  panel.replaceChildren();
  const form=document.createElement('form');
  function field(title, input) {
    const label=document.createElement('label');
    label.textContent=title;
    label.append(input);
    form.append(label);
    return input;
  }
  const title=field('문제 제목 (예: 구구단 퀴즈)',document.createElement('input'));
  const prompt=field('질문 내용',document.createElement('textarea'));
  const kind=field('문제 유형',document.createElement('select'));
  for(const [value,label] of [['MULTIPLE_CHOICE','객관식'],['SHORT_ANSWER','단답형'],['OX','OX']]){
    kind.add(new Option(label,value));
  }
  const options=Array.from({length:4},(_,i)=>field('보기 '+(i+1),document.createElement('input')));
  const answer=field('정답',document.createElement('input'));
  const reward=field('문제풀이 보상시간',document.createElement('input'));
  Object.assign(reward,{type:'number',min:'1',max:'60',value:'5',required:true});
  title.required=prompt.required=answer.required=true;
  kind.onchange=()=>{for(const input of options) input.parentElement.hidden=kind.value!=='MULTIPLE_CHOICE';};
  const status=document.createElement('p');
  status.setAttribute('role','status');
  const list=document.createElement('div');
  let key=crypto.randomUUID();
  form.oninput=()=>{key=crypto.randomUUID();};
  form.onsubmit=e=>e.preventDefault();
  async function perform(action,success) {
    if (!activePanel(stamp,device.id) || form.inert) return;
    form.inert=list.inert=true;
    try { await action(); if(activePanel(stamp,device.id)) status.textContent=success; }
    catch(e){if(activePanel(stamp,device.id)) status.textContent=e.message;}
    finally {form.inert=list.inert=false;}
  }
  function save(send) {
    if(!form.reportValidity()) return;
    const choices=kind.value==='MULTIPLE_CHOICE'?options.map(o=>o.value.trim()).filter(Boolean):kind.value==='OX'?['O','X']:[];
    const correct=answer.value.trim();
    if((choices.length && !choices.includes(correct)) || (kind.value==='MULTIPLE_CHOICE' && choices.length<2)){
      status.textContent='정답과 보기를 확인하세요.';return;
    }
    perform(async()=>{
      await api('/rest/v1/rpc/parent_save_quiz',{method:'POST',body:JSON.stringify({
        target_device:device.id,question_key:key,question_title:title.value.trim(),question_prompt:prompt.value.trim(),
        kind:kind.value,answer:correct,choices,minutes:Number(reward.value),send_now:send
      })});
      if(activePanel(stamp,device.id)) await refreshBank();
    },send?device.child_name+' · 문제 배정 완료':'문제 저장 완료');
  }
  sectionButton(form,'저장만 하기',()=>save(false));
  sectionButton(form,'저장 및 자녀 전송',()=>save(true));
  panel.append(form,status,list);
  async function refreshBank() {
    const rows=await query('quiz_questions',{select:'id,title,prompt,options,correct_answer,explanation',family_id:'eq.'+device.family_id,order:'created_at.desc',limit:'100'});
    if(!activePanel(stamp,device.id)) return;
    list.replaceChildren();
    for(const q of rows){
      const detail=document.createElement('details'),summary=document.createElement('summary');
      summary.textContent=q.title;
      const preview=document.createElement('p');
      preview.style.whiteSpace='pre-line';
      preview.textContent=[q.prompt,...(Array.isArray(q.options)?q.options:[]),'정답: '+q.correct_answer,q.explanation?'해설: '+q.explanation:''].filter(Boolean).join('\n');
      detail.append(summary,preview);
      let requestId=crypto.randomUUID();
      sectionButton(detail,'바로 전송',()=>perform(async()=>{
        await api('/rest/v1/rpc/parent_assign_bank_question',{method:'POST',body:JSON.stringify({target_device:device.id,target_question:q.id,request_id:requestId})});
      },device.child_name+' · 문제 배정 완료'));
      list.append(detail);
    }
  }
  try{await refreshBank();}catch(e){if(activePanel(stamp,device.id)) status.textContent=e.message;}
}
async function load(t){const stamp=++epoch,id=selected?.id;$('panelTitle').textContent=t[0];$('records').textContent='조회 중';try{const rows=await query(t[1],{select:t[2],device_id:'eq.'+id,limit:'100'});if(stamp!==epoch||!session||selected?.id!==id)return;$('records').replaceChildren();if(!rows.length){$('records').textContent='기록 없음';return}for(const r of rows){const pre=document.createElement('pre');pre.textContent=Object.entries(r).map(([k,v])=>k+': '+String(v??'')).join('\n');$('records').append(pre)}}catch(e){if(stamp===epoch)$('records').textContent=e.message}}
$('loginForm').onsubmit=async e=>{e.preventDefault();const b=e.currentTarget.querySelector('button');b.disabled=true;try{session=await api('/auth/v1/token?grant_type=password',{method:'POST',body:JSON.stringify({email:$('email').value.trim(),password:$('password').value})});if(!session?.access_token)throw Error('인증 토큰이 없습니다.');await devices()}catch(err){session=null;message(err.message)}finally{$('password').value='';b.disabled=false}};
$('add').onclick=()=>$('registration').hidden=!$('registration').hidden;$('refresh').onclick=()=>devices().catch(e=>message(e.message));$('back').onclick=()=>{selected=null;$('records').replaceChildren();devices().catch(e=>message(e.message))};document.querySelectorAll('.logout').forEach(b=>b.onclick=async()=>{++epoch;const old=session;session=null;selected=null;$('records').replaceChildren();$('deviceList').replaceChildren();$('registration').hidden=true;page('login');if(old)try{await api('/auth/v1/logout',{method:'POST',headers:{Authorization:'Bearer '+old.access_token}})}catch{message('로컬 로그아웃 완료. 서버 세션 종료 요청 실패.')}});

$('signup').onclick=async()=>{const form=$('loginForm'),b=$('signup');if(!form.reportValidity())return;const email=$('email').value.trim(),password=$('password').value;if(password.length<8){message('비밀번호는 8자 이상으로 설정하세요.');return}if(!window.confirm('이 이메일로 새 부모 계정을 등록할까요?'))return;b.disabled=true;form.querySelector('button').disabled=true;try{await api('/auth/v1/signup',{method:'POST',body:JSON.stringify({email,password})});message('계정 등록 요청 완료. 이메일 확인이 필요한 경우 확인 후 로그인하세요.')}catch(e){message(e.message)}finally{$('password').value='';b.disabled=false;form.querySelector('button').disabled=false}};
$('familySetup').onclick=async()=>{if(!session)return;const name=window.prompt('가족 이름을 입력하세요.','우리 가족');if(name===null||!name.trim())return;const b=$('familySetup');b.disabled=true;try{await api('/rest/v1/rpc/ensure_parent_family_setup',{method:'POST',body:JSON.stringify({target_family_name:name.trim()})});await devices();message('가족 등록 요청 완료. 아이 기기를 연결하세요.')}catch(e){message(e.message)}finally{b.disabled=false}};

function activePanel(stamp,id) {
  return stamp===epoch && session && selected?.id===id;
}
async function showGps() {
  const stamp=++epoch, device=selected, panel=$('records');
  $('panelTitle').textContent=device.child_name+' GPS 위치';
  panel.textContent='최근 위치 조회 중';
  try {
    const [state]=await query('child_devices',{id:'eq.'+device.id,select:'location_sharing_enabled'});
    if (!activePanel(stamp,device.id)) return;
    if (!state?.location_sharing_enabled) { panel.textContent='위치 공유가 꺼져 있어.'; return; }
    const rows=await query('location_updates',{device_id:'eq.'+device.id,select:'latitude,longitude,accuracy_meters,recorded_at',order:'recorded_at.desc.nullslast',limit:'20'});
    if (!activePanel(stamp,device.id)) return;
    panel.replaceChildren();
    const refresh=document.createElement('button');
    refresh.textContent='위치 새로고침';
    refresh.onclick=showGps;
    panel.append(refresh);
    if (!rows.length) {panel.append(' 아직 수신한 위치가 없어.');return;}
    const latest=rows[0];
    const link=document.createElement('a');
    link.textContent='네이버 지도 앱에서 최근 위치 열기';
    link.href='nmap://place?'+new URLSearchParams({lat:latest.latitude,lng:latest.longitude,name:device.child_name,appname:location.origin});
    const p=document.createElement('p');
    p.append(link);
    panel.append(p);
    for (const row of rows) {
      const line=document.createElement('p');
      line.textContent=new Date(row.recorded_at).toLocaleString('ko-KR',{timeZone:'Asia/Seoul'})+' · '+row.latitude+', '+row.longitude+(row.accuracy_meters==null?'':' · 정확도 '+Math.round(row.accuracy_meters)+'m');
      panel.append(line);
    }
  } catch(e) {if(activePanel(stamp,device.id)) panel.textContent=e.message;}
}
async function showLimits() {
  const stamp=++epoch, device=selected, panel=$('records');
  $('panelTitle').textContent=device.child_name+' 사용시간 설정';
  panel.textContent='설정 조회 중';
  try {
    const keys=['weekday_limit_minutes','weekend_limit_minutes'];
    const [settings]=await query('child_devices',{id:'eq.'+device.id,select:keys.join(',')});
    if (!activePanel(stamp,device.id)) return;
    if (!settings) throw Error('기기를 찾을 수 없어.');
    const form=document.createElement('form');
    keys.forEach((key,i)=>{
      const label=document.createElement('label'), input=document.createElement('input');
      label.textContent=i?'주말 허용 시간(분)':'평일 허용 시간(분)';
      Object.assign(input,{name:key,type:'number',min:'0',max:'1440',step:'1',required:true,value:settings[key]??''});
      label.append(input);form.append(label);
    });
    const save=document.createElement('button'), status=document.createElement('p');
    save.textContent='이 아이 설정 저장';form.append(save,status);
    form.onsubmit=async e=>{
      e.preventDefault();if(!activePanel(stamp,device.id)||save.disabled)return;
      save.disabled=true;status.textContent='';
      try {
        const values=Object.fromEntries(keys.map(k=>[k,form.elements[k].valueAsNumber]));
        const result=await api('/rest/v1/child_devices?'+new URLSearchParams({id:'eq.'+device.id,select:'id'}),{method:'PATCH',headers:{Prefer:'return=representation'},body:JSON.stringify(values)});
        if(result?.[0]?.id!==device.id)throw Error('설정을 저장하지 못했어. 부모 계정을 확인해 줘.');
        if(activePanel(stamp,device.id))status.textContent='서버에 저장했어. 기기 적용 여부는 아이 폰에서 확인해 줘.';
      }catch(err){if(activePanel(stamp,device.id))status.textContent=err.message;}finally{save.disabled=false;}
    };
    panel.replaceChildren(form);
  }catch(e){if(activePanel(stamp,device.id))panel.textContent=e.message;}
}
