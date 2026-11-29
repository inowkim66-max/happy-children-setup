'use strict';
const $=id=>document.getElementById(id);let session=null,selected=null,epoch=0;const cfg=window.HC_CONFIG||{};
const tabs=[['사용시간','usage_events','usage_date,package_name,used_minutes'],['앱 목록','app_inventory','app_name,package_name,updated_at'],['앱 제한','usage_policies','package_name,is_allowed,daily_limit_minutes,policy_status'],['알림','notifications','type,message,status,created_at'],['학습','quiz_assignments','question_id,status,earned_minutes'],['보상','reward_transactions','question_title,reward_minutes,granted_date_key']];
function message(s=''){$('message').textContent=s}function page(p){for(const id of ['login','children','dashboard'])$(id).hidden=id!==p;message()}
function config(){const u=new URL(cfg.url);if(u.protocol!=='https:'||u.username||u.password||u.search||u.hash||u.pathname!=='/')throw Error('Supabase HTTPS 프로젝트 URL을 config.js에 설정하세요.');const k=cfg.publicKey||'';if(!k||k.startsWith('sb_secret_'))throw Error('공개 anon 또는 publishable 키만 설정하세요.');if(k.includes('.')){let role;try{role=JSON.parse(atob(k.split('.')[1].replace(/-/g,'+').replace(/_/g,'/'))).role}catch{}if(role!=='anon')throw Error('anon 공개 키만 허용합니다.')}else if(!k.startsWith('sb_publishable_'))throw Error('공개 키 형식을 확인하세요.');return u.origin}
async function api(path,opts={}){const res=await fetch(config()+path,{...opts,headers:{apikey:cfg.publicKey,Authorization:'Bearer '+(session?.access_token||cfg.publicKey),'Content-Type':'application/json',...opts.headers}});const data=await res.json().catch(()=>null);if(!res.ok)throw Error(data?.message||data?.msg||data?.error_description||'서버 요청 실패 ('+res.status+')');return data}
function query(table,params){return api('/rest/v1/'+table+'?'+new URLSearchParams(params))}
async function devices(){const stamp=++epoch;const rows=await query('child_devices',{select:'id,child_name,device_name,last_seen_at,location_sharing_enabled',order:'child_name.asc'});if(stamp!==epoch||!session)return;page('children');$('deviceList').replaceChildren();for(const d of rows){const b=document.createElement('button');b.className='device';b.textContent=d.child_name+' · '+d.device_name;b.onclick=()=>openDevice(d);$('deviceList').append(b)}if(!rows.length)$('deviceList').textContent='등록된 기기가 없습니다.'; const families=await query('families',{select:'id',limit:'1'}); if(stamp===epoch&&session)$('familySetup').hidden=families.length>0;}
async function openDevice(d){selected=d;page('dashboard');$('childTitle').textContent=d.child_name+'의 스마트폰';$('deviceInfo').textContent=d.device_name+' · 마지막 기록: '+(d.last_seen_at||'없음');$('tabs').replaceChildren();[...tabs,['사용시간 설정'],['GPS 위치']].forEach(t=>{const b=document.createElement('button');b.className='secondary';b.textContent=t[0];b.onclick=()=>t.length>1?load(t):t[0]==='GPS 위치'?showGps():showLimits();$('tabs').append(b)});await load(tabs[0])}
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
