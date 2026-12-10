import { buildPublicationText, getIstanbulSlot, sortContentByUsage } from './core.js';

const APP = 'https://noor-alabad.pages.dev';
const CHANNEL = 'https://whatsapp.com/channel/0029VbA3P5TGJP8DdnGlQi2r';
const TZ = 'Europe/Istanbul';
const SESSION_SECONDS = 6 * 60 * 60;
const encoder = new TextEncoder();
const json = (data, status=200) => new Response(JSON.stringify(data), {status, headers:{'content-type':'application/json; charset=utf-8','cache-control':'no-store','x-content-type-options':'nosniff','referrer-policy':'no-referrer'}});
const base64 = bytes => {
  let raw=''; for(const byte of bytes) raw += String.fromCharCode(byte);
  return btoa(raw).replace(/=/g,'').replace(/\+/g,'-').replace(/\//g,'_');
};
const unbase64 = value => Uint8Array.from(atob(value.replace(/-/g,'+').replace(/_/g,'/').padEnd(Math.ceil(value.length/4)*4,'=')), c=>c.charCodeAt(0));
async function sha(value) { return new Uint8Array(await crypto.subtle.digest('SHA-256',encoder.encode(value))); }
function equal(a,b) { if(a.length!==b.length)return false; let diff=0; for(let i=0;i<a.length;i++) diff|=a[i]^b[i]; return diff===0; }
function isAuthorized(request,env) {
  return (async () => {
    const token=(request.headers.get('authorization')||'').replace(/^Bearer\s+/i,'').trim();
    if(!token||token.length<30)return false;
    const tokenHash=base64(await sha(token));
    const session=await env.DB.prepare('SELECT expires_at FROM admin_sessions WHERE token_hash=?').bind(tokenHash).first();
    if(!session)return false;
    if(Number(session.expires_at)<=Date.now()) {
      await env.DB.prepare('DELETE FROM admin_sessions WHERE token_hash=?').bind(tokenHash).run();
      return false;
    }
    return true;
  })();
}
function localDate(timestamp) {
  const parts=Object.fromEntries(new Intl.DateTimeFormat('en-CA',{timeZone:TZ,year:'numeric',month:'2-digit',day:'2-digit'}).formatToParts(new Date(timestamp)).map(x=>[x.type,x.value]));
  return parts.year+'-'+parts.month+'-'+parts.day;
}
async function sendTelegram(env,message) {
  if(!env.TELEGRAM_BOT_TOKEN||!env.TELEGRAM_CHAT_ID)return {status:'not_configured'};
  const response=await fetch('https://api.telegram.org/bot'+env.TELEGRAM_BOT_TOKEN+'/sendMessage',{
    method:'POST',headers:{'content-type':'application/json'},
    body:JSON.stringify({chat_id:env.TELEGRAM_CHAT_ID,text:message,disable_web_page_preview:true,reply_markup:{inline_keyboard:[[{text:'فتح قناة واتساب',url:CHANNEL}]]}})
  });
  const data=await response.json().catch(()=>({}));
  return response.ok&&data.ok?{status:'sent',messageId:String(data.result?.message_id||'')}:{status:'failed',detail:String(data.description||('Telegram HTTP '+response.status)).slice(0,250)};
}
async function logTelegram(env,postId,result) {
  await env.DB.prepare('UPDATE scheduled_posts SET telegram_status=?,telegram_message_id=? WHERE id=?').bind(result.status,result.messageId||null,postId).run();
  await env.DB.prepare('INSERT INTO delivery_log(id,post_id,channel,status,detail,created_at) VALUES(?,?,?,?,?,?)').bind(crypto.randomUUID(),postId,'telegram',result.status,result.detail||result.messageId||null,new Date().toISOString()).run();
}

function telegramHtml(value) {
  return String(value||'').replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;')
    .replace(/\*\*(.+?)\*\*/gs,'<b>$1</b>').replace(/_(.+?)_/gs,'<i>$1</i>')
    .replace(/`([^`]+)`/g,'<code>$1</code>')
    .replace(/\[([^\]]+)\]\((https:\/\/[^)\s]+)\)/g,'<a href="$2">$1</a>');
}
function validateManualPost(body) {
  const title=String(body.title||'').trim(),text=String(body.body||'').trim();
  if(!title||title.length>180)throw new Error('العنوان مطلوب وبحد أقصى 180 حرفًا.');
  if(!text||text.length>4096)throw new Error('نص المنشور مطلوب وبحد أقصى 4096 حرفًا.');
  const date=new Date(body.publishAt);
  if(!Number.isFinite(date.getTime()))throw new Error('موعد النشر غير صالح.');
  const repeat=['none','daily','weekly'].includes(body.repeatRule)?body.repeatRule:'none';
  let buttons=Array.isArray(body.buttons)?body.buttons:[];
  if(buttons.length>8)throw new Error('الحد الأقصى 8 أزرار.');
  buttons=buttons.map(x=>{const label=String(x.text||'').trim(),url=String(x.url||'').trim();if(!label||label.length>40||!/^https:\/\//i.test(url))throw new Error('كل زر يحتاج عنوانًا ورابط HTTPS صالحًا.');return {text:label,url};});
  const mediaUrl=String(body.mediaUrl||'').trim();
  if(mediaUrl&&(!/^https:\/\//i.test(mediaUrl)||mediaUrl.length>1500))throw new Error('رابط الوسائط يجب أن يكون HTTPS.');
  return {title,body:text,publishAt:date.toISOString(),repeatRule:repeat,buttons,mediaUrl:mediaUrl||null};
}
async function sendManualTelegram(env,post) {
  if(!env.TELEGRAM_BOT_TOKEN||!env.TELEGRAM_CHAT_ID)return {status:'not_configured',detail:'إعدادات تيليجرام غير مكتملة.'};
  const buttons=JSON.parse(post.buttons_json||'[]');
  const reply_markup=buttons.length?{inline_keyboard:buttons.map(x=>[{text:x.text,url:x.url}])}:undefined;
  const text='<b>'+telegramHtml(post.title)+'</b>\n\n'+telegramHtml(post.body);
  const mediaKind=post.media_url&&/\.mp4(?:\?|$)/i.test(post.media_url)?'video':'photo';
  const endpoint=post.media_url?(mediaKind==='video'?'sendVideo':'sendPhoto'):'sendMessage';
  if(post.media_url&&text.length>1024)return {status:'failed',detail:'عند إرفاق صورة أو فيديو يجب ألا يتجاوز العنوان والنص 1024 حرفًا.'};
  const payload=post.media_url?{chat_id:env.TELEGRAM_CHAT_ID,[mediaKind]:post.media_url,caption:text,parse_mode:'HTML',reply_markup}:{chat_id:env.TELEGRAM_CHAT_ID,text,parse_mode:'HTML',reply_markup,disable_web_page_preview:true};
  const response=await fetch('https://api.telegram.org/bot'+env.TELEGRAM_BOT_TOKEN+'/'+endpoint,{method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify(payload)});
  const data=await response.json().catch(()=>({}));
  return response.ok&&data.ok?{status:'sent',messageId:String(data.result?.message_id||'')}:{status:'failed',detail:String(data.description||('Telegram HTTP '+response.status)).slice(0,250)};
}
async function deliverManualPost(env,post) {
  const claimed=await env.DB.prepare("UPDATE manual_posts SET status='sending',last_error=NULL WHERE id=? AND status IN ('scheduled','failed')").bind(post.id).run();
  if(!claimed.meta?.changes)return {status:'skipped'};
  let result;try{result=await sendManualTelegram(env,post);}catch(e){result={status:'failed',detail:String(e?.message||e).slice(0,250)};}
  const now=new Date();
  if(result.status==='sent'&&post.repeat_rule!=='none'){
    const next=new Date(post.publish_at),step=post.repeat_rule==='daily'?1:7;
    do { next.setUTCDate(next.getUTCDate()+step); } while(next<=now);
    await env.DB.prepare("UPDATE manual_posts SET status='scheduled',publish_at=?,sent_at=?,last_error=NULL WHERE id=?").bind(next.toISOString(),now.toISOString(),post.id).run();
  }
  else await env.DB.prepare('UPDATE manual_posts SET status=?,sent_at=?,last_error=? WHERE id=?').bind(result.status==='sent'?'sent':'failed',result.status==='sent'?now.toISOString():null,result.detail||null,post.id).run();
  return result;
}
async function runDueManualPosts(env,timestamp) {
  const due=await env.DB.prepare("SELECT * FROM manual_posts WHERE status='scheduled' AND publish_at<=? ORDER BY publish_at ASC LIMIT 20").bind(new Date(timestamp).toISOString()).all();
  const results=[];for(const post of due.results||[])results.push({id:post.id,...await deliverManualPost(env,post)});return results;
}

async function notifyPost(env,post) {
  const text='🌿 منشور جاهز لقناة نُور الأَبَد\n\n'+buildPublicationText(post)+'\n\nانسخ النص من لوحة النشر ثم انشره يدويًا في قناة واتساب.';
  try { const result=await sendTelegram(env,text); await logTelegram(env,post.id,result); return result; }
  catch(error) { const result={status:'failed',detail:String(error?.message||error).slice(0,250)}; await logTelegram(env,post.id,result); return result; }
}
async function runSchedule(env,timestamp) {
  const slot=getIstanbulSlot(timestamp);
  if(!slot.slot)return {created:false,reason:'outside_schedule'};
  const existing=await env.DB.prepare('SELECT id FROM scheduled_posts WHERE local_date=? AND slot=?').bind(slot.localDate,slot.slot).first();
  if(existing)return {created:false,reason:'already_created'};
  const choices=await env.DB.prepare('SELECT id,title,body,source_label,source_url,times_used,last_used FROM content_library WHERE slot=? AND enabled=1 AND body NOT IN (SELECT body FROM scheduled_posts WHERE local_date=?)').bind(slot.slot,slot.localDate).all();
  const item=sortContentByUsage(choices.results||[])[0];
  if(!item)return {created:false,reason:'content_unavailable'};
  const post={id:crypto.randomUUID(),local_date:slot.localDate,slot:slot.slot,title:item.title,body:item.body,source_label:item.source_label,source_url:item.source_url};
  try {
    await env.DB.prepare("INSERT INTO scheduled_posts(id,local_date,slot,title,body,source_label,source_url,status,telegram_status,created_at) VALUES(?,?,?,?,?,?,?,'pending','not_configured',?)")
      .bind(post.id,post.local_date,post.slot,post.title,post.body,post.source_label,post.source_url,new Date(timestamp).toISOString()).run();
  } catch(error) {
    const duplicate=await env.DB.prepare('SELECT id FROM scheduled_posts WHERE local_date=? AND slot=?').bind(slot.localDate,slot.slot).first();
    if(duplicate)return {created:false,reason:'already_created'};
    throw error;
  }
  await env.DB.prepare('UPDATE content_library SET times_used=times_used+1,last_used=? WHERE id=?').bind(slot.localDate,item.id).run();
  const notification=await notifyPost(env,post);
  return {created:true,notification:notification.status};
}
async function page() {
  return new Response(PAGE,{headers:{
    'content-type':'text/html; charset=utf-8','cache-control':'no-store',
    'x-content-type-options':'nosniff','referrer-policy':'no-referrer','x-frame-options':'DENY',
    'content-security-policy':"default-src 'self'; script-src 'unsafe-inline' https://cdn.tailwindcss.com; style-src 'unsafe-inline' https://fonts.googleapis.com; font-src https://fonts.gstatic.com; connect-src 'self'; base-uri 'none'; frame-ancestors 'none'"
  }});
}
async function route(request,env,url) {
  const path=url.pathname;
  if(path==='/api/health'&&request.method==='GET')return json({ok:true,service:'Noor Al-Abad Publisher',database:Boolean(env.DB),telegramConfigured:Boolean(env.TELEGRAM_BOT_TOKEN&&env.TELEGRAM_CHAT_ID),timeZone:TZ});
  if(path==='/api/auth/login'&&request.method==='POST') {
    if(typeof env.ADMIN_PASSWORD!=='string'||env.ADMIN_PASSWORD.length===0)return json({error:'قيمة ADMIN_PASSWORD غير متاحة وقت التشغيل. أعد حفظ السر في Variables and Secrets.'},503);
    if(env.ADMIN_PASSWORD.length<20)return json({error:'قيمة ADMIN_PASSWORD موجودة لكنها أقصر من 20 حرفًا. استخدم 20 حرفًا على الأقل.'},503);
    const body=await request.json().catch(()=>({}));
    const ip=request.headers.get('CF-Connecting-IP')||'unknown';
    const ipHash=base64(await sha(ip+':noor-alabad-publisher'));
    const now=Date.now();
    const prior=await env.DB.prepare('SELECT attempts,window_started FROM auth_rate_limits WHERE ip_hash=?').bind(ipHash).first();
    if(prior&&now-Number(prior.window_started)<900000&&Number(prior.attempts)>=5)return json({error:'محاولات دخول كثيرة. أعد المحاولة بعد 15 دقيقة.'},429);
    if(prior&&now-Number(prior.window_started)<900000)await env.DB.prepare('UPDATE auth_rate_limits SET attempts=attempts+1 WHERE ip_hash=?').bind(ipHash).run();
    else await env.DB.prepare('INSERT OR REPLACE INTO auth_rate_limits(ip_hash,attempts,window_started) VALUES(?,1,?)').bind(ipHash,now).run();
    if(!equal(await sha(String(body.password||'')),await sha(env.ADMIN_PASSWORD)))return json({error:'كلمة المرور غير صحيحة.'},401);
    await env.DB.prepare('DELETE FROM auth_rate_limits WHERE ip_hash=?').bind(ipHash).run();
    const token=base64(crypto.getRandomValues(new Uint8Array(32)));
    const expiresAt=Date.now()+SESSION_SECONDS*1000;
    await env.DB.prepare('INSERT INTO admin_sessions(token_hash,expires_at,created_at) VALUES(?,?,?)').bind(base64(await sha(token)),expiresAt,new Date().toISOString()).run();
    await env.DB.prepare('DELETE FROM admin_sessions WHERE expires_at<=?').bind(Date.now()).run();
    return json({token,expiresIn:SESSION_SECONDS});
  }
  if(path.startsWith('/api/admin/')&&!await isAuthorized(request,env))return json({error:'الجلسة غير صالحة. سجّل الدخول مجددًا.'},401);

  if(path==='/api/admin/queue'&&request.method==='GET') {
    const [manual,automatic]=await Promise.all([
      env.DB.prepare('SELECT * FROM manual_posts ORDER BY publish_at ASC LIMIT 100').all(),
      env.DB.prepare('SELECT * FROM scheduled_posts ORDER BY local_date DESC,slot ASC LIMIT 60').all()
    ]);
    const hours={morning:'08:00:00',midday:'14:00:00',evening:'20:00:00'};
    const auto=(automatic.results||[]).map(p=>({...p,kind:'automatic',status:p.status==='pending'?'scheduled':p.status,publish_at:new Date(p.local_date+'T'+(hours[p.slot]||'08:00:00')+'+03:00').toISOString(),repeat_rule:'auto',telegram_status:p.telegram_status,buttons_json:'[]'}));
    const posts=[...(manual.results||[]).map(p=>({...p,kind:'manual'})),...auto].sort((a,b)=>String(a.publish_at).localeCompare(String(b.publish_at)));
    return json({posts});
  }
  if(path==='/api/admin/queue'&&request.method==='POST') {
    const body=await request.json().catch(()=>({}));let value;try{value=validateManualPost(body);}catch(e){return json({error:e.message},400);}
    if(new Date(value.publishAt).getTime()<Date.now()-60000)return json({error:'موعد النشر يجب أن يكون في المستقبل. استخدم النشر الفوري للمنشور الآن.'},400);
    const id=crypto.randomUUID(),now=new Date().toISOString();
    await env.DB.prepare("INSERT INTO manual_posts(id,title,body,publish_at,repeat_rule,status,buttons_json,media_url,created_at) VALUES(?,?,?,?,?,'scheduled',?,?,?)").bind(id,value.title,value.body,value.publishAt,value.repeatRule,JSON.stringify(value.buttons),value.mediaUrl,now).run();
    return json({ok:true,id},201);
  }
  if(path.startsWith('/api/admin/queue/')&&request.method==='PUT') {
    const id=path.split('/').pop(),body=await request.json().catch(()=>({}));
    const old=await env.DB.prepare("SELECT id FROM manual_posts WHERE id=? AND status IN ('scheduled','failed')").bind(id).first();
    if(!old)return json({error:'المنشور غير موجود أو بدأ إرساله بالفعل.'},404);
    let value;try{value=validateManualPost(body);}catch(e){return json({error:e.message},400);}
    if(new Date(value.publishAt).getTime()<Date.now()-60000)return json({error:'موعد النشر يجب أن يكون في المستقبل.'},400);
    await env.DB.prepare("UPDATE manual_posts SET title=?,body=?,publish_at=?,repeat_rule=?,buttons_json=?,media_url=?,status='scheduled',last_error=NULL WHERE id=?").bind(value.title,value.body,value.publishAt,value.repeatRule,JSON.stringify(value.buttons),value.mediaUrl,id).run();
    return json({ok:true});
  }
  if(path.startsWith('/api/admin/queue/')&&request.method==='DELETE') {
    const id=path.split('/').pop(),result=await env.DB.prepare("DELETE FROM manual_posts WHERE id=? AND status IN ('scheduled','failed')").bind(id).run();
    return result.meta?.changes?json({ok:true}):json({error:'لا يمكن حذف منشور بدأ إرساله أو أُرسل.'},409);
  }
  if(path.startsWith('/api/admin/queue/')&&path.endsWith('/send-now')&&request.method==='POST') {
    const id=path.split('/')[4],post=await env.DB.prepare("SELECT * FROM manual_posts WHERE id=? AND status IN ('scheduled','failed')").bind(id).first();
    if(!post)return json({error:'المنشور غير موجود أو غير قابل للإرسال.'},404);
    const result=await deliverManualPost(env,{...post,publish_at:new Date().toISOString()});
    return json(result,result.status==='failed'?502:200);
  }

  if(path==='/api/admin/overview'&&request.method==='GET') {
    const [total,today,pending,sent,manualTotal,manualPending,manualSentToday,manualSentTotal,next]=await Promise.all([
      env.DB.prepare('SELECT COUNT(*) AS n FROM scheduled_posts').first(),
      env.DB.prepare('SELECT COUNT(*) AS n FROM scheduled_posts WHERE local_date=?').bind(localDate(Date.now())).first(),
      env.DB.prepare("SELECT COUNT(*) AS n FROM scheduled_posts WHERE status='pending'").first(),
      env.DB.prepare("SELECT COUNT(*) AS n FROM scheduled_posts WHERE telegram_status='sent'").first(),
      env.DB.prepare('SELECT COUNT(*) AS n FROM manual_posts').first(),
      env.DB.prepare("SELECT COUNT(*) AS n FROM manual_posts WHERE status='scheduled'").first(),
      env.DB.prepare("SELECT COUNT(*) AS n FROM manual_posts WHERE status='sent' AND date(sent_at)=date('now')").first(),
      env.DB.prepare("SELECT COUNT(*) AS n FROM manual_posts WHERE status='sent'").first(),
      env.DB.prepare("SELECT publish_at FROM manual_posts WHERE status='scheduled' ORDER BY publish_at ASC LIMIT 1").first()
    ]);
    return json({total:Number(total.n)+Number(manualTotal.n),today:Number(today.n)+Number(manualSentToday.n),pending:Number(pending.n)+Number(manualPending.n),telegramSent:Number(sent.n)+Number(manualSentTotal.n),telegramConfigured:Boolean(env.TELEGRAM_BOT_TOKEN&&env.TELEGRAM_CHAT_ID),nextPublishAt:next?.publish_at||null});
  }
  if(path==='/api/admin/posts'&&request.method==='GET') {
    const posts=await env.DB.prepare('SELECT * FROM scheduled_posts ORDER BY created_at DESC LIMIT 40').all();
    return json({posts:posts.results||[]});
  }
  if(path==='/api/admin/action'&&request.method==='POST') {
    const body=await request.json().catch(()=>({}));
    if(!/^[0-9a-f-]{36}$/i.test(String(body.id||''))||!['published','skipped'].includes(body.status))return json({error:'بيانات المنشور غير صالحة.'},400);
    const result=await env.DB.prepare('UPDATE scheduled_posts SET status=?,published_at=? WHERE id=?').bind(body.status,body.status==='published'?new Date().toISOString():null,body.id).run();
    return result.meta?.changes?json({ok:true}):json({error:'المنشور غير موجود.'},404);
  }
  if(path==='/api/admin/retry'&&request.method==='POST') {
    const body=await request.json().catch(()=>({}));
    const post=await env.DB.prepare('SELECT * FROM scheduled_posts WHERE id=?').bind(String(body.id||'')).first();
    if(!post)return json({error:'المنشور غير موجود.'},404);
    const result=await notifyPost(env,post);
    return json(result,result.status==='failed'?502:200);
  }
  if(path==='/api/admin/test-telegram'&&request.method==='POST') {
    const result=await sendTelegram(env,'✅ اختبار اتصال منصة نُور الأَبَد. تم تأكيد الاتصال بنجاح.');
    return result.status==='failed'?json({error:result.detail||'فشل اختبار تيليجرام.',detail:result.detail,status:result.status},502):json({ok:true,status:result.status});
  }
  return path.startsWith('/api/')?json({error:'المسار غير موجود.'},404):page();
}
const PAGE = `<!doctype html>
<html lang="ar" dir="rtl">
<head>
<meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover">
<meta name="theme-color" content="#09090B"><title>نُور الأبد — Publisher Studio</title>
<link rel="preconnect" href="https://fonts.googleapis.com"><link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
<link href="https://fonts.googleapis.com/css2?family=IBM+Plex+Sans+Arabic:wght@400;500;600;700&display=swap" rel="stylesheet">
<script defer src="https://cdn.tailwindcss.com"></script>
<style>
:root{color-scheme:dark;--bg:#09090B;--panel:rgba(255,255,255,.035);--panel2:#111114;--line:rgba(255,255,255,.08);--muted:#8b8b98;--text:#f4f4f5;--green:#4ade80;--gold:#d7b76d;--purple:#a78bfa}
*{box-sizing:border-box}body{margin:0;background:radial-gradient(ellipse at 76% -18%,rgba(124,58,237,.13),transparent 38%),radial-gradient(ellipse at 10% 5%,rgba(34,197,94,.07),transparent 30%),var(--bg);color:var(--text);font:14px/1.7 "IBM Plex Sans Arabic",system-ui,sans-serif;min-height:100vh}
button,input,textarea,select{font:inherit}button{cursor:pointer}.shell{min-height:100vh;display:grid;grid-template-columns:248px minmax(0,1fr)}.sidebar{height:100vh;position:sticky;top:0;border-left:1px solid var(--line);padding:22px 16px;background:rgba(12,12,15,.82);backdrop-filter:blur(22px);display:flex;flex-direction:column;z-index:5}.brand{display:flex;align-items:center;gap:12px;padding:4px 7px 25px}.brand-mark{width:38px;height:38px;border-radius:13px;background:linear-gradient(145deg,#d7b76d,#856b36);color:#17130a;display:grid;place-items:center;font-size:22px;font-weight:700;box-shadow:0 6px 24px #d7b76d22}.brand strong{display:block;font-size:15px;letter-spacing:.2px}.brand small{color:var(--muted);font-size:11px}.nav-label{color:#62626e;font-size:10px;letter-spacing:1.4px;padding:12px 10px 7px}.nav{display:grid;gap:5px}.nav button{border:1px solid transparent;background:transparent;color:#a1a1aa;text-align:right;padding:10px 12px;border-radius:10px;display:flex;align-items:center;gap:11px;transition:.2s}.nav button:hover{background:#ffffff08;color:#fff}.nav button.active{background:linear-gradient(90deg,#a78bfa14,#a78bfa08);border-color:#a78bfa2b;color:#e9ddff}.nav svg{width:17px;height:17px;opacity:.85}.side-bottom{margin-top:auto}.connection{border:1px solid var(--line);border-radius:13px;padding:12px;background:#ffffff04}.connection-line{display:flex;align-items:center;gap:8px;font-size:12px}.dot{width:7px;height:7px;border-radius:50%;background:#52525b}.dot.online{background:var(--green);box-shadow:0 0 0 4px #4ade8019;animation:pulse 1.8s infinite}@keyframes pulse{50%{box-shadow:0 0 0 7px #4ade8000}}.connection small{display:block;color:var(--muted);font-size:10px;margin-top:5px}
.main{min-width:0;padding:28px clamp(16px,3vw,42px) 50px;max-width:1600px;width:100%;margin:auto}.topbar{display:flex;justify-content:space-between;align-items:center;gap:18px;margin-bottom:28px}.eyebrow{font-size:11px;color:#9b9ba7;letter-spacing:.5px}.page-title{font-size:25px;font-weight:700;margin:2px 0 0;letter-spacing:-.5px}.top-actions{display:flex;align-items:center;gap:10px}.avatar{width:34px;height:34px;border-radius:50%;border:1px solid var(--line);background:#1c1c24;display:grid;place-items:center;color:#d7b76d;font-weight:700}.pill{border:1px solid var(--line);border-radius:999px;padding:6px 11px;color:#b7b7c1;font-size:11px;display:flex;align-items:center;gap:7px;background:#ffffff04}.pill .dot{width:6px;height:6px}.grid-stats{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:13px;margin-bottom:16px}.card{border:1px solid var(--line);background:linear-gradient(145deg,rgba(255,255,255,.045),rgba(255,255,255,.018));border-radius:16px;box-shadow:0 12px 40px #00000014;backdrop-filter:blur(12px);transition:border-color .2s,transform .2s}.card:hover{border-color:#ffffff17}.stat{padding:17px 18px;min-height:116px;position:relative;overflow:hidden}.stat:after{content:"";position:absolute;width:90px;height:90px;border-radius:50%;background:var(--glow,#a78bfa);filter:blur(55px);opacity:.13;left:-20px;top:-25px}.stat-top{display:flex;justify-content:space-between;align-items:center;color:#a1a1aa;font-size:11px}.stat-icon{width:30px;height:30px;border:1px solid var(--line);border-radius:9px;display:grid;place-items:center;color:var(--accent,#c4b5fd)}.stat-icon svg{width:15px}.stat-number{font-size:27px;font-weight:700;line-height:1.2;margin-top:14px;letter-spacing:-1px}.stat-foot{color:#71717a;font-size:10px;margin-top:4px}.bento{display:grid;grid-template-columns:minmax(0,1.55fr) minmax(280px,.85fr);gap:14px}.panel{padding:19px}.panel-head{display:flex;align-items:center;justify-content:space-between;gap:12px;margin-bottom:16px}.panel-head h2{font-size:14px;margin:0;font-weight:600}.panel-head p{font-size:11px;color:var(--muted);margin:2px 0 0}.muted{color:var(--muted)}.btn{border:1px solid transparent;border-radius:10px;padding:9px 14px;font-size:12px;font-weight:600;display:inline-flex;align-items:center;justify-content:center;gap:8px;transition:transform .18s,background .18s,border-color .18s}.btn:active{transform:scale(.97)}.btn-primary{background:#e8d6a6;color:#19150c}.btn-primary:hover{background:#f4e4b9}.btn-ghost{background:#ffffff06;border-color:var(--line);color:#dedee4}.btn-ghost:hover{background:#ffffff0d;border-color:#ffffff20}.btn-danger{background:#ef444412;color:#fca5a5;border-color:#ef44442c}.btn-small{padding:6px 9px;font-size:10px}.btn svg{width:15px;height:15px}.schedule-list{display:grid;gap:9px}.schedule-row{display:grid;grid-template-columns:48px minmax(0,1fr) auto;align-items:center;gap:12px;border:1px solid var(--line);background:#ffffff03;border-radius:12px;padding:11px}.time-box{height:43px;border-radius:10px;background:#a78bfa12;color:#d9c9ff;display:grid;place-items:center;font-size:11px;font-weight:600}.schedule-row strong{font-size:12px;display:block}.schedule-row small{font-size:10px;color:var(--muted)}.status{font-size:10px;padding:4px 8px;border-radius:99px;border:1px solid var(--line);color:#a1a1aa;white-space:nowrap}.status.sent{color:#86efac;background:#4ade800c;border-color:#4ade8028}.status.failed{color:#fca5a5;background:#ef44440c;border-color:#ef44442a}.status.scheduled{color:#c4b5fd;background:#a78bfa0d;border-color:#a78bfa2c}.status.sending{color:#fcd34d}.activity{display:grid;gap:13px}.activity-item{display:flex;gap:11px;align-items:flex-start}.activity-icon{width:29px;height:29px;border-radius:9px;background:#ffffff08;border:1px solid var(--line);display:grid;place-items:center;color:#c4b5fd;flex:none}.activity-icon svg{width:14px}.activity-item strong{font-size:11px;display:block}.activity-item small{color:var(--muted);font-size:10px}.editor-grid{display:grid;grid-template-columns:minmax(0,1fr) 350px;gap:16px;align-items:start}.form-card{padding:20px}.field{display:grid;gap:6px;margin-bottom:14px}.field label{font-size:11px;color:#b4b4bf}.input,.textarea,.select{width:100%;border:1px solid var(--line);border-radius:10px;background:#0d0d11;color:#f4f4f5;padding:10px 12px;outline:none;transition:border .2s,box-shadow .2s;font-size:12px}.input:focus,.textarea:focus,.select:focus{border-color:#a78bfa80;box-shadow:0 0 0 3px #a78bfa13}.textarea{min-height:170px;resize:vertical;line-height:1.8}.toolbar{display:flex;gap:6px;flex-wrap:wrap;margin-bottom:7px}.tool{width:30px;height:29px;border-radius:7px;border:1px solid var(--line);background:#ffffff06;color:#ddd;display:grid;place-items:center;font-size:12px}.tool:hover{background:#a78bfa20;border-color:#a78bfa50}.two{display:grid;grid-template-columns:1fr 1fr;gap:11px}.button-editor{border:1px solid var(--line);border-radius:11px;padding:11px;margin-bottom:9px;background:#ffffff03}.button-editor-row{display:grid;grid-template-columns:1fr 1.5fr auto;gap:7px}.preview-wrap{position:sticky;top:20px}.phone{width:100%;max-width:340px;margin:auto;border:7px solid #292930;border-radius:31px;background:#111827;overflow:hidden;box-shadow:0 20px 55px #0008}.phone-top{height:26px;background:#17212b;display:flex;justify-content:center;align-items:center}.phone-notch{width:75px;height:13px;border-radius:10px;background:#080b0f}.tg-head{background:#17212b;padding:12px;display:flex;gap:10px;align-items:center;border-bottom:1px solid #ffffff0a}.tg-avatar{width:34px;height:34px;border-radius:50%;background:#2b5278;display:grid;place-items:center;font-size:17px}.tg-head strong{font-size:12px;display:block}.tg-head small{font-size:9px;color:#a4b2bf}.tg-body{min-height:270px;padding:14px 10px;background:radial-gradient(#263746 1px,transparent 1px),#0e1923;background-size:16px 16px}.tg-message{background:#182533;border-radius:12px 12px 12px 4px;padding:11px;color:#e8edf2;font:12px/1.7 "IBM Plex Sans Arabic",sans-serif;white-space:pre-wrap;overflow-wrap:anywhere;box-shadow:0 2px 4px #0003}.tg-message b{color:white}.tg-source{font-size:9px;color:#70b7e8;margin-top:8px}.tg-time{text-align:left;font:9px Arial;color:#8b9bab;margin-top:5px}.tg-buttons{display:grid;gap:4px;margin-top:5px}.tg-button{background:#20394b;color:#76b9e7;text-align:center;border-radius:5px;padding:7px;font:11px Arial}.phone-caption{text-align:center;color:#858591;font-size:10px;margin:12px 0}.queue{display:grid;gap:10px}.queue-card{padding:15px}.queue-top{display:flex;justify-content:space-between;gap:12px;align-items:flex-start}.queue-card h3{font-size:13px;margin:0}.queue-card p{font-size:11px;color:#aaaab5;white-space:pre-wrap;margin:10px 0}.queue-meta{font-size:10px;color:var(--muted);display:flex;gap:12px;flex-wrap:wrap}.queue-actions{display:flex;gap:6px;flex-wrap:wrap;margin-top:12px}.empty{padding:32px;text-align:center;color:var(--muted);border:1px dashed var(--line);border-radius:14px}.settings-grid{display:grid;grid-template-columns:1fr 1fr;gap:14px}.notice{padding:12px;border:1px solid #d7b76d33;background:#d7b76d0a;color:#d9cba7;border-radius:11px;font-size:11px;line-height:1.8}.success{color:#86efac}.error{color:#fca5a5}.hidden{display:none!important}.toast{position:fixed;bottom:22px;left:22px;z-index:30;background:#18181f;border:1px solid var(--line);border-radius:12px;padding:12px 16px;box-shadow:0 12px 40px #0009;font-size:12px;transform:translateY(20px);opacity:0;transition:.25s;pointer-events:none}.toast.show{transform:translateY(0);opacity:1}.mobile-menu{display:none}
@media(max-width:1050px){.grid-stats{grid-template-columns:repeat(2,1fr)}.editor-grid{grid-template-columns:minmax(0,1fr) 310px}.shell{grid-template-columns:220px minmax(0,1fr)}}
@media(max-width:780px){.shell{display:block}.sidebar{height:auto;position:relative;padding:10px 13px;border-left:0;border-bottom:1px solid var(--line)}.brand{padding:3px 4px 10px}.nav-label,.side-bottom{display:none}.nav{display:flex;overflow:auto;gap:6px}.nav button{white-space:nowrap;padding:8px 10px;font-size:11px}.main{padding:19px 13px 35px}.topbar{margin-bottom:18px}.page-title{font-size:21px}.editor-grid{grid-template-columns:1fr}.preview-wrap{position:static;grid-row:1}.phone{max-width:320px}.settings-grid{grid-template-columns:1fr}.bento{grid-template-columns:1fr}}
@media(max-width:430px){.grid-stats{gap:8px}.stat{padding:12px;min-height:100px}.stat-number{font-size:23px}.stat-top{font-size:10px}.top-actions .pill{display:none}.two{grid-template-columns:1fr}.schedule-row{grid-template-columns:42px 1fr auto;padding:9px}.panel{padding:14px}.form-card{padding:14px}.button-editor-row{grid-template-columns:1fr 1fr}.button-editor-row button{grid-column:1/-1}}
</style></head>
<body>
<div id="loginView" class="min-h-screen flex items-center justify-center p-5">
 <div class="card w-full max-w-md p-8">
  <div class="brand justify-center"><div class="brand-mark">ن</div><div><strong>نُور الأبد</strong><small>Publisher Studio · مساحة خاصة</small></div></div>
  <h1 class="text-xl font-bold text-center mt-3">تسجيل دخول المدير</h1><p class="text-center muted text-xs mt-2 mb-6">بوابة إدارة النشر والجدولة لقناة تيليجرام</p>
  <form id="loginForm"><div class="field"><label>كلمة المرور</label><input id="password" class="input" type="password" autocomplete="current-password" required placeholder="أدخل كلمة مرور المدير"></div><button id="loginButton" class="btn btn-primary w-full" type="button">دخول إلى المنصة <span>←</span></button></form>
  <script>
  (() => {
    const form = document.getElementById('loginForm');
    const button = document.getElementById('loginButton');
    const password = document.getElementById('password');
    const errorBox = document.getElementById('loginError');
    if (!form || !button || !password || !errorBox) return;
    let busy = false;
    const showError = message => { errorBox.textContent = message || 'تعذر تسجيل الدخول. حاول مجددًا.'; };
    const login = async event => {
      if (event) { event.preventDefault(); event.stopPropagation(); event.stopImmediatePropagation(); }
      if (busy) return false;
      if (!password.value) { showError('أدخل كلمة مرور المدير أولًا.'); password.focus(); return false; }
      busy = true;
      button.disabled = true;
      button.textContent = 'جارٍ التحقق…';
      errorBox.textContent = '';
      const controller = new AbortController();
      const timer = setTimeout(() => controller.abort(), 20000);
      try {
        const response = await fetch('/api/auth/login', {
          method: 'POST',
          credentials: 'same-origin',
          cache: 'no-store',
          headers: { 'Content-Type': 'application/json', 'Accept': 'application/json' },
          body: JSON.stringify({ password: password.value }),
          signal: controller.signal
        });
        const data = await response.json().catch(() => ({}));
        if (!response.ok) throw new Error(data.error || ('تعذر تسجيل الدخول (HTTP ' + response.status + ').'));
        if (!data.token || typeof data.token !== 'string') throw new Error('الخادم لم يُرجع رمز جلسة صالحًا.');
        sessionStorage.setItem('noorPublisherSession', data.token);
        password.value = '';
        button.textContent = 'تم التحقق، جارٍ فتح المنصة…';
        location.reload();
      } catch (error) {
        showError(error.name === 'AbortError' ? 'انتهت مهلة الاتصال بالخادم. تحقق من الاتصال ثم حاول مجددًا.' : (error.message || 'تعذر الاتصال بالخادم.'));
        button.disabled = false;
        button.textContent = 'دخول إلى المنصة ←';
        busy = false;
      } finally {
        clearTimeout(timer);
      }
      return false;
    };
    button.addEventListener('click', login, true);
    form.addEventListener('submit', login, true);
    window.addEventListener('error', event => {
      if (errorBox && !sessionStorage.getItem('noorPublisherSession')) showError('خطأ JavaScript: ' + (event.message || 'تعذر تشغيل الواجهة.'));
    });
    window.addEventListener('unhandledrejection', event => {
      if (errorBox && !sessionStorage.getItem('noorPublisherSession')) showError('خطأ في تشغيل الصفحة: ' + String(event.reason && event.reason.message || event.reason || 'سبب غير معروف'));
    });
  })();
  </script>
  <div id="loginError" class="error text-xs mt-3" role="alert"></div><p class="muted text-center text-[10px] mt-6">جلسة آمنة · لا يتم تخزين كلمة المرور في المتصفح</p>
 </div>
</div>
<div id="appView" class="shell hidden">
 <aside class="sidebar">
  <div class="brand"><div class="brand-mark">ن</div><div><strong>NOOR STUDIO</strong><small>Publisher workspace</small></div></div>
  <div class="nav-label">WORKSPACE</div>
  <nav class="nav">
   <button class="active" data-page="dashboard"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7"><rect x="3" y="3" width="8" height="8" rx="2"/><rect x="13" y="3" width="8" height="5" rx="2"/><rect x="13" y="10" width="8" height="11" rx="2"/><rect x="3" y="13" width="8" height="8" rx="2"/></svg>نظرة عامة</button>
   <button data-page="composer"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7"><path d="M12 20h9"/><path d="M16.5 3.5a2.12 2.12 0 0 1 3 3L8 18l-4 1 1-4Z"/></svg>محرر المنشورات</button>
   <button data-page="queue"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7"><path d="M8 6h13M8 12h13M8 18h13"/><path d="M3 6h.01M3 12h.01M3 18h.01"/></svg>طابور النشر</button>
   <button data-page="settings"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7"><circle cx="12" cy="12" r="3"/><path d="m19.4 15 .1.1 1.4 1.1-1.4 2.4-1.7-.6a8 8 0 0 1-1.5.9l-.3 1.8h-2.8l-.3-1.8a8 8 0 0 1-1.5-.9l-1.7.6-1.4-2.4 1.4-1.1a7 7 0 0 1 0-1.8l-1.4-1.1 1.4-2.4 1.7.6a8 8 0 0 1 1.5-.9l.3-1.8h2.8l.3 1.8a8 8 0 0 1 1.5.9l1.7-.6 1.4 2.4-1.4 1.1a7 7 0 0 1 0 1.7Z"/></svg>الإعدادات والاتصال</button>
  </nav>
  <div class="side-bottom"><div class="connection"><div class="connection-line"><span id="sideDot" class="dot"></span><span id="sideStatus">جارٍ فحص الاتصال</span></div><small>Telegram Bot API · Cloudflare Worker</small></div><button id="logoutButton" class="btn btn-ghost w-full mt-3">تسجيل الخروج</button><p class="muted text-[10px] mt-4 px-2">NOOR AL-ABAD · v2.0</p></div>
 </aside>
 <main class="main">
  <header class="topbar"><div><div class="eyebrow">NOOR AL-ABAD / PUBLISHER</div><h1 id="pageTitle" class="page-title">نظرة عامة</h1></div><div class="top-actions"><div class="pill"><span id="topDot" class="dot"></span><span id="topStatus">غير متصل</span></div><button id="quickCompose" class="btn btn-primary"><span>＋</span> منشور جديد</button><div class="avatar">ن</div></div></header>
  <section id="page-dashboard" class="page">
   <div class="grid-stats">
    <div class="card stat" style="--accent:#c4b5fd;--glow:#8b5cf6"><div class="stat-top"><span>إجمالي المنشورات</span><span class="stat-icon"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M8 6h13M8 12h13M8 18h13M3 6h.01M3 12h.01M3 18h.01"/></svg></span></div><div id="statTotal" class="stat-number">—</div><div class="stat-foot">منشورات في النظام</div></div>
    <div class="card stat" style="--accent:#86efac;--glow:#22c55e"><div class="stat-top"><span>منشورات اليوم</span><span class="stat-icon"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M8 2v4m8-4v4M3 10h18M5 4h14a2 2 0 0 1 2 2v14H3V6a2 2 0 0 1 2-2Z"/></svg></span></div><div id="statToday" class="stat-number">—</div><div class="stat-foot">تم إنشاؤها اليوم</div></div>
    <div class="card stat" style="--accent:#fcd34d;--glow:#eab308"><div class="stat-top"><span>في قائمة الانتظار</span><span class="stat-icon"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/></svg></span></div><div id="statPending" class="stat-number">—</div><div class="stat-foot">منشورات تنتظر موعدها</div></div>
    <div class="card stat" style="--accent:#86efac;--glow:#16a34a"><div class="stat-top"><span>إرسال تيليجرام</span><span class="stat-icon"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="m22 2-7 20-4-9-9-4Z"/><path d="M22 2 11 13"/></svg></span></div><div id="statSent" class="stat-number">—</div><div class="stat-foot">عمليات إرسال ناجحة</div></div>
   </div>
   <div class="bento">
    <section class="card panel"><div class="panel-head"><div><h2>الجدولة القادمة</h2><p>مواعيد النشر التلقائي بتوقيت إسطنبول</p></div><button class="btn btn-ghost btn-small" data-go="queue">عرض الطابور ←</button></div><div class="schedule-list" id="dashboardQueue"><div class="empty">جارٍ تحميل المنشورات…</div></div></section>
    <section class="card panel"><div class="panel-head"><div><h2>حالة المنصة</h2><p>مراقبة اتصال خدمة النشر</p></div><span class="status sent">LIVE</span></div><div class="activity">
     <div class="activity-item"><div class="activity-icon">●</div><div><strong id="botState">فحص اتصال البوت</strong><small>Telegram Bot API</small></div></div>
     <div class="activity-item"><div class="activity-icon">◷</div><div><strong>الجدولة التلقائية</strong><small>08:00 · 14:00 · 20:00</small></div></div>
     <div class="activity-item"><div class="activity-icon">◈</div><div><strong>قاعدة البيانات</strong><small>Cloudflare D1 · منطقة أوروبا</small></div></div>
     <div class="activity-item"><div class="activity-icon">↗</div><div><strong>أقرب موعد</strong><small id="nextCountdown">جارٍ الحساب…</small></div></div>
    </div><button class="btn btn-ghost w-full mt-5" data-go="settings">إعدادات الاتصال</button></section>
   </div>
   <section class="card panel mt-4"><div class="panel-head"><div><h2>إجراءات سريعة</h2><p>ابدأ إدارة المحتوى من هنا</p></div></div><div class="flex flex-wrap gap-2"><button class="btn btn-primary" data-go="composer">＋ إنشاء منشور</button><button class="btn btn-ghost" data-go="queue">إدارة الطابور</button><button class="btn btn-ghost" id="dashboardTest">اختبار اتصال تيليجرام</button></div></section>
  </section>
  <section id="page-composer" class="page hidden">
   <div class="editor-grid">
    <section class="card form-card">
     <div class="panel-head"><div><h2 id="editorHeading">إنشاء منشور جديد</h2><p>اكتب الرسالة وشاهد معاينتها قبل إضافتها إلى الطابور</p></div><span class="status scheduled">DRAFT</span></div>
     <form id="composerForm">
      <div class="field"><label for="postTitle">عنوان داخلي للمنشور</label><input id="postTitle" class="input" maxlength="180" required placeholder="مثال: تذكير بأذكار المساء"></div>
      <div class="field"><label for="postBody">نص الرسالة</label><div class="toolbar"><button type="button" class="tool" data-wrap="**" title="عريض"><b>B</b></button><button type="button" class="tool" data-wrap="_" title="مائل"><i>I</i></button><button type="button" class="tool" data-wrap="\`" title="شفرة">&lt;/&gt;</button><button type="button" class="tool" data-link="1" title="إضافة رابط">↗</button></div><textarea id="postBody" class="textarea" maxlength="4096" required placeholder="اكتب محتوى المنشور هنا…&#10;&#10;استخدم **النص العريض** أو _المائل_ أو \`الشفرة\` أو [رابط](https://example.com)"></textarea><div class="flex justify-between muted text-[10px]"><span>تنسيق Telegram: HTML آمن يُحوّل من Markdown المبسط</span><span id="charCount">0 / 4096</span></div></div>
      <div class="field"><label>زر تفاعلي (اختياري)</label><div id="buttonsEditor"></div><button type="button" id="addButton" class="btn btn-ghost btn-small">＋ إضافة زر رابط</button></div>
      <div class="field"><label for="mediaUrl">رابط صورة أو فيديو مباشر (HTTPS)</label><input id="mediaUrl" class="input" type="url" placeholder="https://example.com/image.jpg"><small class="muted text-[10px]">يجب أن يكون الرابط مباشرًا ومتاحًا لخوادم Telegram. رفع الملفات من الجهاز يتطلب إضافة تخزين وسائط.</small></div>
      <div class="two"><div class="field"><label for="publishAt">تاريخ ووقت النشر</label><input id="publishAt" class="input" type="datetime-local" required></div><div class="field"><label for="repeatRule">التكرار</label><select id="repeatRule" class="select"><option value="none">مرة واحدة</option><option value="daily">يوميًا</option><option value="weekly">أسبوعيًا</option></select></div></div>
      <div class="notice mb-4">المواعيد تُحفظ بالتوقيت المحلي للجهاز وتُرسل من الخادم عند حلولها. تأكد من ضبط ساعة جهازك على توقيت إسطنبول.</div>
      <div class="flex flex-wrap gap-2"><button class="btn btn-primary" id="scheduleButton" type="submit">إضافة إلى الجدولة <span>↗</span></button><button class="btn btn-ghost" id="sendNowButton" type="button">إرسال الآن</button><button class="btn btn-ghost" id="clearDraft" type="button">مسح المسودة</button></div>
     </form>
    </section>
    <aside class="preview-wrap"><div class="panel-head"><div><h2>معاينة مباشرة</h2><p>شكل الرسالة داخل قناة تيليجرام</p></div><span class="status">LIVE PREVIEW</span></div>
     <div class="phone"><div class="phone-top"><div class="phone-notch"></div></div><div class="tg-head"><div class="tg-avatar">ن</div><div><strong>نُور الأَبَد</strong><small>قناة · معاينة المنشور</small></div></div><div class="tg-body"><div class="tg-message"><div id="previewTitle"><b>عنوان المنشور</b></div><div id="previewBody" class="mt-2">سيظهر نص منشورك هنا مباشرة أثناء الكتابة…</div><div id="previewMedia" class="hidden mt-2 text-sky-300 text-xs">▧ مرفق وسائط بالرابط</div><div class="tg-time">الآن ✓✓</div></div><div id="previewButtons" class="tg-buttons"></div></div></div><div class="phone-caption">هذه معاينة تقريبية لتنسيق الرسالة والأزرار.</div>
    </aside>
   </div>
  </section>
  <section id="page-queue" class="page hidden"><div class="card panel"><div class="panel-head"><div><h2>طابور النشر</h2><p>المنشورات المجدولة وحالات الإرسال الفعلية</p></div><div class="flex gap-2"><button class="btn btn-ghost btn-small" id="queueRefresh">تحديث</button><button class="btn btn-primary btn-small" data-go="composer">＋ منشور جديد</button></div></div><div id="queueList" class="queue"><div class="empty">جارٍ تحميل الطابور…</div></div></div></section>
  <section id="page-settings" class="page hidden"><div class="settings-grid">
   <section class="card panel"><div class="panel-head"><div><h2>اتصال Telegram Bot API</h2><p>حالة إعدادات الربط المحفوظة في Cloudflare</p></div><span id="settingsStatus" class="status">UNKNOWN</span></div><div class="activity"><div class="activity-item"><div class="activity-icon">●</div><div><strong>Bot Token</strong><small>محفوظ كـ Secret في Cloudflare Worker</small></div></div><div class="activity-item"><div class="activity-icon">◎</div><div><strong>معرّف القناة</strong><small>محفوظ كـ Secret في Cloudflare Worker</small></div></div></div><div class="notice mt-4">لأمان الحساب، لا نعرض Bot Token ولا نطلب إدخاله في المتصفح. إدارة الأسرار تتم من Cloudflare → Workers & Pages → noor-alabad-publisher → Settings → Variables and Secrets.</div><button id="settingsTest" class="btn btn-primary w-full mt-4">اختبار اتصال فعلي وإرسال رسالة تجريبية</button><p id="testResult" class="muted text-xs mt-3"></p></section>
   <section class="card panel"><div class="panel-head"><div><h2>تفضيلات مساحة العمل</h2><p>إعدادات محلية لهذا المتصفح فقط</p></div></div><div class="field"><label>منطقة العرض</label><input class="input" value="Europe/Istanbul (UTC+3)" readonly></div><div class="field"><label>أوقات النشر الآلي للمحتوى اليومي</label><input class="input" value="08:00 · 14:00 · 20:00" readonly></div><div class="field"><label>حفظ المسودات</label><input class="input" value="LocalStorage — على هذا الجهاز فقط" readonly></div><div class="notice">المسودات وتفضيلات المحرر محلية. المنشورات المجدولة تحفظ في قاعدة البيانات، ويقوم Worker بإرسالها حتى عند إغلاق المتصفح.</div></section>
  </div></section>
 </main>
</div>
<div id="toast" class="toast"></div>
<script>
const SESSION='noorPublisherSession',DRAFT='noorPublisherDraftV2';let token=()=>sessionStorage.getItem(SESSION)||'',posts=[],editingId=null,toastTimer=null;
const $=id=>document.getElementById(id),esc=s=>String(s??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
async function submitLogin(e){if(e)e.preventDefault();const b=$('loginButton');if(b.disabled)return;b.disabled=true;b.textContent='جارٍ التحقق…';$('loginError').textContent='';try{const d=await api('/api/auth/login',{method:'POST',body:JSON.stringify({password:$('password').value})});if(!d.token)throw Error('لم يتم إنشاء جلسة.');sessionStorage.setItem(SESSION,d.token);$('password').value='';showApp();await boot()}catch(x){$('loginError').textContent=x.message}finally{b.disabled=false;b.textContent='دخول إلى المنصة ←'}}
$('loginButton').addEventListener('click',submitLogin);
$('loginForm').addEventListener('submit',submitLogin);
function toast(msg,error=false){const t=$('toast');t.textContent=msg;t.style.borderColor=error?'#ef444455':'#4ade8044';t.classList.add('show');clearTimeout(toastTimer);toastTimer=setTimeout(()=>t.classList.remove('show'),3200)}
async function api(path,options={}){const headers={'Content-Type':'application/json',...(options.headers||{})};if(token())headers.Authorization='Bearer '+token();const c=new AbortController(),timer=setTimeout(()=>c.abort(),15000);let r;try{r=await fetch(path,{...options,headers,signal:c.signal})}catch(e){throw Error(e.name==='AbortError'?'انتهت مهلة الاتصال بالخادم.':'تعذر الاتصال: '+e.message)}finally{clearTimeout(timer)}const d=await r.json().catch(()=>({error:'استجابة غير صالحة من الخادم.'}));if(r.status===401){sessionStorage.removeItem(SESSION);showLogin()}if(!r.ok)throw Error(d.error||d.detail||'HTTP '+r.status);return d}
function showLogin(){$('loginView').classList.remove('hidden');$('appView').classList.add('hidden')}
function showApp(){$('loginView').classList.add('hidden');$('appView').classList.remove('hidden')}
function go(page){document.querySelectorAll('.page').forEach(x=>x.classList.add('hidden'));$('page-'+page).classList.remove('hidden');document.querySelectorAll('.nav button').forEach(x=>x.classList.toggle('active',x.dataset.page===page));$('pageTitle').textContent=({dashboard:'نظرة عامة',composer:'محرر المنشورات',queue:'طابور النشر',settings:'الإعدادات والاتصال'})[page];if(page==='queue')loadQueue();if(page==='dashboard')refreshOverview()}
document.querySelectorAll('[data-page]').forEach(b=>b.addEventListener('click',()=>go(b.dataset.page)));document.querySelectorAll('[data-go]').forEach(b=>b.addEventListener('click',()=>go(b.dataset.go)));$('quickCompose').onclick=()=>newComposer();$('logoutButton').onclick=()=>{sessionStorage.removeItem(SESSION);showLogin()};

function statusClass(s){return s==='sent'||s==='published'?'sent':s==='failed'?'failed':s==='sending'?'sending':s==='cancelled'||s==='skipped'?'':'scheduled'}
function statusName(s){return ({scheduled:'مجدول',pending:'مجدول',sending:'قيد الإرسال',sent:'تم الإرسال',published:'تم النشر',failed:'فشل الإرسال',cancelled:'ملغي',skipped:'تم التجاوز'})[s]||s}
function localDateInput(date){const d=new Date(date.getTime()-date.getTimezoneOffset()*60000);return d.toISOString().slice(0,16)}
function nextDaily(){const now=new Date(),hours=[8,14,20];for(const h of hours){const d=new Date(now);d.setHours(h,0,0,0);if(d>now)return d}const d=new Date(now);d.setDate(d.getDate()+1);d.setHours(8,0,0,0);return d}
function countdown(date){let ms=date-Date.now();if(ms<0)return 'الآن';const h=Math.floor(ms/3600000),m=Math.floor(ms%3600000/60000),s=Math.floor(ms%60000/1000);return (h? h+' س ':'')+m+' د '+s+' ث'}
let nextTick=null,countdownTarget=null;function tick(){const n=countdownTarget&&countdownTarget>Date.now()?countdownTarget:nextDaily();$('nextCountdown').textContent=countdown(n);clearTimeout(nextTick);nextTick=setTimeout(tick,1000)}
async function refreshOverview(){try{const o=await api('/api/admin/overview');$('statTotal').textContent=o.total??0;$('statToday').textContent=o.today??0;$('statPending').textContent=o.pending??0;$('statSent').textContent=o.telegramSent??0;const online=!!o.telegramConfigured;['sideDot','topDot'].forEach(id=>$(id).classList.toggle('online',online));$('sideStatus').textContent=online?'إعداد تيليجرام مكتمل':'إعداد الاتصال ناقص';$('topStatus').textContent=online?'مُهيّأ':'غير متصل';$('botState').textContent=online?'الإعداد مكتمل — اختبر الإرسال':'تحقق من أسرار الاتصال';$('settingsStatus').textContent=online?'CONFIGURED':'NOT CONFIGURED';$('settingsStatus').className='status '+(online?'sent':'failed');countdownTarget=o.nextPublishAt?new Date(o.nextPublishAt):nextDaily();$('nextCountdown').textContent=countdown(countdownTarget);const q=await api('/api/admin/queue');const upcoming=(q.posts||[]).filter(p=>p.status==='scheduled').slice(0,4);$('dashboardQueue').innerHTML=upcoming.length?upcoming.map(p=>'<div class="schedule-row"><div class="time-box">'+new Date(p.publish_at).toLocaleTimeString('ar',{hour:'2-digit',minute:'2-digit'})+'</div><div><strong>'+esc(p.title)+'</strong><small>'+new Date(p.publish_at).toLocaleDateString('ar')+' · '+(p.repeat_rule==='daily'?'يتكرر يوميًا':p.repeat_rule==='weekly'?'يتكرر أسبوعيًا':'مرة واحدة')+'</small></div><span class="status scheduled">مجدول</span></div>').join(''):'<div class="empty">لا توجد منشورات يدوية قادمة. أنشئ منشورًا جديدًا لبدء الجدولة.</div>'}catch(e){toast(e.message,true)}}
function markdownHtml(value){let s=esc(value);s=s.replace(/\*\*(.+?)\*\*/gs,'<b>$1</b>').replace(/_(.+?)_/gs,'<i>$1</i>').replace(/\`([^\`]+)\`/g,'<code>$1</code>').replace(/\[([^\]]+)\]\((https:\/\/[^)\s]+)\)/g,'<a href="$2">$1</a>');return s.replace(/\n/g,'<br>')}
function updatePreview(){const title=$('postTitle').value||'عنوان المنشور';const body=$('postBody').value||'سيظهر نص منشورك هنا مباشرة أثناء الكتابة…';$('previewTitle').innerHTML='<b>'+esc(title)+'</b>';$('previewBody').innerHTML=markdownHtml(body);$('previewMedia').classList.toggle('hidden',!$('mediaUrl').value.trim());const buttons=[...document.querySelectorAll('.button-editor')].map(x=>({text:x.querySelector('[data-button-text]').value,url:x.querySelector('[data-button-url]').value})).filter(x=>x.text&&x.url);$('previewButtons').innerHTML=buttons.map(x=>'<div class="tg-button">'+esc(x.text)+'</div>').join('');$('charCount').textContent=$('postBody').value.length+' / 4096';saveDraft()}
function saveDraft(){const draft={title:$('postTitle').value,body:$('postBody').value,mediaUrl:$('mediaUrl').value,publishAt:$('publishAt').value,repeatRule:$('repeatRule').value,buttons:[...document.querySelectorAll('.button-editor')].map(x=>({text:x.querySelector('[data-button-text]').value,url:x.querySelector('[data-button-url]').value}))};localStorage.setItem(DRAFT,JSON.stringify(draft))}
function addButton(data={}){const box=document.createElement('div');box.className='button-editor';box.innerHTML='<div class="button-editor-row"><input class="input" data-button-text maxlength="40" placeholder="نص الزر" value="'+esc(data.text||'')+'"><input class="input" data-button-url placeholder="https://..." value="'+esc(data.url||'')+'"><button type="button" class="btn btn-danger btn-small remove-button">حذف</button></div>';box.querySelector('.remove-button').onclick=()=>{box.remove();updatePreview()};box.querySelectorAll('input').forEach(x=>x.addEventListener('input',updatePreview));$('buttonsEditor').appendChild(box);updatePreview()}
function resetForm(){editingId=null;$('composerForm').reset();$('buttonsEditor').innerHTML='';$('editorHeading').textContent='إنشاء منشور جديد';$('scheduleButton').textContent='إضافة إلى الجدولة ↗';$('publishAt').value=localDateInput(new Date(Date.now()+3600000));$('repeatRule').value='none';updatePreview();localStorage.removeItem(DRAFT)}
function newComposer(){resetForm();go('composer')}
function restoreDraft(){try{const d=JSON.parse(localStorage.getItem(DRAFT)||'null');if(!d)return;$('postTitle').value=d.title||'';$('postBody').value=d.body||'';$('mediaUrl').value=d.mediaUrl||'';$('publishAt').value=d.publishAt||localDateInput(new Date(Date.now()+3600000));$('repeatRule').value=d.repeatRule||'none';$('buttonsEditor').innerHTML='';(d.buttons||[]).forEach(addButton);updatePreview()}catch{}}
['postTitle','postBody','mediaUrl','publishAt','repeatRule'].forEach(id=>$(id).addEventListener('input',updatePreview));$('addButton').onclick=()=>addButton();document.querySelectorAll('[data-wrap]').forEach(b=>b.onclick=()=>{const ta=$('postBody'),a=ta.selectionStart,z=ta.selectionEnd,mark=b.dataset.wrap,selected=ta.value.slice(a,z)||'النص';ta.setRangeText(mark+selected+mark,a,z,'select');ta.focus();updatePreview()});document.querySelector('[data-link]').onclick=()=>{const ta=$('postBody'),a=ta.selectionStart,z=ta.selectionEnd,selected=ta.value.slice(a,z)||'نص الرابط';ta.setRangeText('['+selected+'](https://example.com)',a,z,'select');ta.focus();updatePreview()};
$('clearDraft').onclick=()=>{if(confirm('مسح المسودة المحلية؟')){localStorage.removeItem(DRAFT);resetForm();toast('تم مسح المسودة')}};$('composerForm').addEventListener('submit',e=>{e.preventDefault();savePost(false)});$('sendNowButton').onclick=()=>savePost(true);
async function savePost(sendNow){const body={title:$('postTitle').value,body:$('postBody').value,publishAt:sendNow?new Date().toISOString():new Date($('publishAt').value).toISOString(),repeatRule:sendNow?'none':$('repeatRule').value,mediaUrl:$('mediaUrl').value,buttons:[...document.querySelectorAll('.button-editor')].map(x=>({text:x.querySelector('[data-button-text]').value,url:x.querySelector('[data-button-url]').value})).filter(x=>x.text||x.url)};if(!body.title.trim()||!body.body.trim())return toast('أدخل عنوان المنشور ونصه.',true);if(!sendNow&&new Date(body.publishAt)<=new Date())return toast('حدد موعدًا مستقبليًا أو استخدم الإرسال الآن.',true);const b=sendNow?$('sendNowButton'):$('scheduleButton');b.disabled=true;try{let id=editingId;if(editingId){await api('/api/admin/queue/'+encodeURIComponent(editingId),{method:'PUT',body:JSON.stringify(body)})}else{const r=await api('/api/admin/queue',{method:'POST',body:JSON.stringify(body)});id=r.id}if(sendNow){await api('/api/admin/queue/'+encodeURIComponent(id)+'/send-now',{method:'POST',body:'{}'});toast('تم إرسال المنشور إلى تيليجرام')}else toast(editingId?'تم تحديث المنشور':'أضيف المنشور إلى طابور النشر');localStorage.removeItem(DRAFT);resetForm();go('queue');await loadQueue()}catch(e){toast(e.message,true)}finally{b.disabled=false}}
async function loadQueue(){try{const d=await api('/api/admin/queue');posts=d.posts||[];const el=$('queueList');el.innerHTML=posts.length?posts.map(p=>'<article class="card queue-card"><div class="queue-top"><div><h3>'+esc(p.title)+'</h3><div class="queue-meta mt-2"><span>◷ '+new Date(p.publish_at).toLocaleString('ar',{dateStyle:'medium',timeStyle:'short'})+'</span><span>'+(p.repeat_rule==='daily'?'تكرار يومي':p.repeat_rule==='weekly'?'تكرار أسبوعي':'مرة واحدة')+'</span></div></div><span class="status '+statusClass(p.status)+'">'+statusName(p.status)+'</span></div><p>'+esc(p.body.slice(0,220))+(p.body.length>220?'…':'')+'</p>'+(p.last_error?'<div class="error text-xs">'+esc(p.last_error)+'</div>':'')+(p.telegram_status?'<div class="queue-meta">Telegram: '+esc(p.telegram_status)+'</div>':'')+'<div class="queue-actions">'+(p.kind!=='automatic'&&(p.status==='scheduled'||p.status==='failed')?'<button class="btn btn-primary btn-small" data-send="'+p.id+'">إرسال الآن</button><button class="btn btn-ghost btn-small" data-edit="'+p.id+'">تعديل</button><button class="btn btn-danger btn-small" data-delete="'+p.id+'">حذف</button>':'')+'</div></article>').join(''):'<div class="empty">الطابور فارغ. أنشئ منشورًا جديدًا وحدد موعده.</div>'}catch(e){toast(e.message,true)}}
$('queueList').addEventListener('click',async e=>{const b=e.target.closest('button');if(!b)return;const p=posts.find(x=>x.id===(b.dataset.edit||b.dataset.delete||b.dataset.send));if(!p)return;try{if(b.dataset.delete){if(!confirm('حذف هذا المنشور من الطابور؟'))return;await api('/api/admin/queue/'+p.id,{method:'DELETE'});toast('تم حذف المنشور')}else if(b.dataset.send){if(!confirm('إرسال المنشور الآن إلى القناة؟'))return;await api('/api/admin/queue/'+p.id+'/send-now',{method:'POST',body:'{}'});toast('تم إرسال المنشور')}else if(b.dataset.edit){editingId=p.id;$('postTitle').value=p.title;$('postBody').value=p.body;$('mediaUrl').value=p.media_url||'';$('publishAt').value=localDateInput(new Date(p.publish_at));$('repeatRule').value=p.repeat_rule;$('buttonsEditor').innerHTML='';JSON.parse(p.buttons_json||'[]').forEach(addButton);$('editorHeading').textContent='تعديل المنشور';$('scheduleButton').textContent='حفظ التعديلات';go('composer');updatePreview();return}await loadQueue();await refreshOverview()}catch(x){toast(x.message,true)}});
async function testTelegram(){const el=$('testResult');el.textContent='جارٍ إرسال رسالة اختبار حقيقية…';el.className='muted text-xs mt-3';try{const d=await api('/api/admin/test-telegram',{method:'POST',body:'{}'});el.textContent='نجح الاختبار: قبل Telegram API الرسالة التجريبية.';el.className='success text-xs mt-3';$('sideStatus').textContent='اتصال تيليجرام مؤكد';$('topStatus').textContent='متصل فعليًا';$('botState').textContent='تم التحقق من إرسال رسالة';$('settingsStatus').textContent='VERIFIED';toast('اتصال تيليجرام ناجح')}catch(e){el.textContent='فشل الاختبار: '+e.message;el.className='error text-xs mt-3';toast(e.message,true)}}
$('settingsTest').onclick=testTelegram;$('dashboardTest').onclick=testTelegram;$('queueRefresh').onclick=loadQueue;
async function boot(){go('dashboard');restoreDraft();await refreshOverview();tick();}if(token()){showApp();boot().catch(e=>toast(e.message,true))}else showLogin();
</script>
</body></html>`;

export default {
  async fetch(request,env) {
    try {
      const url=new URL(request.url);
      if(request.method==='GET'&&(url.pathname==='/'||url.pathname==='/index.html'))return page();
      return await route(request,env,url);
    } catch(error) {
      console.error('publisher_error',String(error?.message||error));
      return json({error:'حدث خطأ داخلي. راجع سجل الخدمة.'},500);
    }
  },
  async scheduled(controller,env,context) {
    context.waitUntil(Promise.all([runSchedule(env,controller.scheduledTime),runDueManualPosts(env,controller.scheduledTime)]).then(results=>console.log('scheduled_and_queue_result',JSON.stringify(results))));
  }
};
