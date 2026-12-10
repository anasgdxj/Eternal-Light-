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
    'content-security-policy':"default-src 'self'; script-src 'unsafe-inline'; style-src 'unsafe-inline'; connect-src 'self'; base-uri 'none'; frame-ancestors 'none'"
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
  if(path==='/api/admin/overview'&&request.method==='GET') {
    const [total,today,pending,sent]=await Promise.all([
      env.DB.prepare('SELECT COUNT(*) AS n FROM scheduled_posts').first(),
      env.DB.prepare('SELECT COUNT(*) AS n FROM scheduled_posts WHERE local_date=?').bind(localDate(Date.now())).first(),
      env.DB.prepare("SELECT COUNT(*) AS n FROM scheduled_posts WHERE status='pending'").first(),
      env.DB.prepare("SELECT COUNT(*) AS n FROM scheduled_posts WHERE telegram_status='sent'").first()
    ]);
    return json({total:total.n,today:today.n,pending:pending.n,telegramSent:sent.n,telegramConfigured:Boolean(env.TELEGRAM_BOT_TOKEN&&env.TELEGRAM_CHAT_ID)});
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
    const result=await sendTelegram(env,'✅ اختبار إشعارات النشر لقناة نُور الأَبَد.');
    return json(result,result.status==='failed'?502:200);
  }
  return path.startsWith('/api/')?json({error:'المسار غير موجود.'},404):page();
}
const PAGE = `<!doctype html><html lang="ar" dir="rtl"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><meta name="theme-color" content="#0c3428"><title>مركز النشر | نور الأبد</title><style>
:root{color-scheme:dark;--bg:#081b16;--panel:#102d23;--line:#285641;--gold:#d7b76d;--text:#f6f0e4;--muted:#b7c8bd}*{box-sizing:border-box}body{margin:0;background:radial-gradient(ellipse at 90% 0,#194834,transparent 35%),var(--bg);color:var(--text);font:15px/1.65 system-ui,sans-serif}.wrap{max-width:950px;margin:auto;padding:22px 14px 50px}.head{display:flex;align-items:center;gap:12px;margin-bottom:24px}.mark{border:1px solid #987d48;border-radius:14px;padding:7px 13px;color:var(--gold);font-size:24px}.head h1{font-size:20px;margin:0}.muted{color:var(--muted);font-size:13px}.panel,.post{background:var(--panel);border:1px solid var(--line);border-radius:17px;padding:18px}.login{max-width:420px;margin:55px auto}.field{width:100%;background:#071a14;border:1px solid var(--line);border-radius:11px;padding:13px;color:var(--text);margin:14px 0;font:inherit}button,.link{border:0;border-radius:10px;padding:10px 13px;background:var(--gold);color:#1b271e;font:inherit;font-weight:700;text-decoration:none;cursor:pointer}.secondary{background:#1c4434;color:var(--text);border:1px solid var(--line)}.danger{background:#4a2b28;color:#ffe3dc}.stats{display:grid;grid-template-columns:repeat(4,1fr);gap:10px;margin:14px 0}.stat{background:#0b251c;border:1px solid var(--line);border-radius:13px;padding:14px}.stat b{display:block;font-size:25px;color:var(--gold)}.toolbar,.actions,.badges{display:flex;gap:8px;align-items:center;flex-wrap:wrap}.toolbar{justify-content:space-between}.posts{display:grid;gap:11px;margin-top:14px}.post h3{margin:0;font-size:16px}.postbody{white-space:pre-wrap;margin:11px 0}.tag{border:1px solid var(--line);border-radius:99px;padding:2px 8px;font-size:11px;color:var(--muted)}.source{font-size:12px;color:#d8d2c0;overflow-wrap:anywhere}.source a{color:var(--gold)}.notice{border:1px solid #806942;background:#332c1d;color:#f3e2b6;border-radius:12px;padding:11px;margin:12px 0;font-size:13px}.error{color:#ffafa3;min-height:22px}.hidden{display:none!important}footer{text-align:center;color:#92a99b;font-size:12px;margin-top:24px}footer a{color:var(--gold)}@media(max-width:650px){.stats{grid-template-columns:repeat(2,1fr)}.toolbar{align-items:flex-start;flex-direction:column}}
</style><body><main class="wrap"><header class="head"><div class="mark">ن</div><div><h1>نُور الأَبَد</h1><div class="muted">مركز النشر الخاص — غير مرتبط بالموقع العام</div></div></header>
<section id="login" class="panel login"><h2>دخول المدير</h2><div class="muted">مساحة خاصة لإدارة منشورات القناة.</div><form id="form"><input id="pw" class="field" type="password" placeholder="كلمة مرور المدير" autocomplete="current-password" required><button id="loginBtn" type="submit" onclick="document.getElementById(&quot;err&quot;).textContent=&quot;تم الضغط على زر الدخول؛ جارٍ بدء التحقق.&quot;">دخول آمن</button></form><div id="err" class="error" role="alert" aria-live="assertive"></div><noscript><div class="notice">يلزم تفعيل JavaScript لتسجيل الدخول إلى لوحة الإدارة.</div></noscript></section>
<section id="app" class="hidden"><div id="notice" class="notice hidden"></div><div class="stats"><div class="stat"><b id="total">0</b><span>كل المنشورات</span></div><div class="stat"><b id="today">0</b><span>منشورات اليوم</span></div><div class="stat"><b id="pending">0</b><span>بانتظار النشر</span></div><div class="stat"><b id="sent">0</b><span>تنبيهات تيليجرام</span></div></div><section class="panel"><div class="toolbar"><div><b>الجدولة اليومية</b><div class="muted">08:00 · 14:00 · 20:00 — توقيت إسطنبول</div></div><div class="actions"><button id="refresh" class="secondary">تحديث</button><button id="test" class="secondary">اختبار تيليجرام</button><button id="logout" class="danger">خروج</button></div></div><div class="notice">يجهّز النظام النص ويرسله إلى تيليجرام. النشر في قناة واتساب خطوة يدوية: انسخ النص، افتح القناة، ثم أكّد النشر هنا.</div><div id="posts" class="posts"></div></section></section>
<footer>نُور الأَبَد · <a href="${APP}" target="_blank" rel="noopener">الموقع</a> · <a href="${CHANNEL}" target="_blank" rel="noopener">قناة واتساب</a></footer></main>
<script>
const key='noorPublisherSession',login=document.getElementById('login'),app=document.getElementById('app'),cache=new Map();const token=()=>sessionStorage.getItem(key)||'';function showLogin(){login.classList.remove('hidden');app.classList.add('hidden')}function showApp(){login.classList.add('hidden');app.classList.remove('hidden')}
async function call(path,options={}){const headers={'Content-Type':'application/json',...(options.headers||{})};if(token())headers.Authorization='Bearer '+token();const controller=new AbortController(),timer=setTimeout(()=>controller.abort(),12000);let r;try{r=await fetch(path,{...options,headers,signal:controller.signal})}catch(e){if(e&&e.name==='AbortError')throw Error('انتهت مهلة الاتصال بعد 12 ثانية؛ الخادم لم يرد.');throw Error('تعذر الاتصال بالخادم: '+(e&&e.message?e.message:'تحقق من اتصال الإنترنت.'))}finally{clearTimeout(timer)}const d=await r.json().catch(()=>({error:'استجابة الخادم ليست JSON (HTTP '+r.status+').'}));if(r.status===401){sessionStorage.removeItem(key);showLogin()}if(!r.ok)throw Error(d.error||'تعذر تنفيذ العملية (HTTP '+r.status+').');return d}
const esc=s=>String(s??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
function textOf(p){return [p.title,p.body,p.source_label?'📚 المصدر: '+p.source_label+(p.source_url?'\\n'+p.source_url:''):'','🌿 تطبيق نُور الأَبَد\\n${APP}'].filter(Boolean).join('\\n\\n')}
async function refresh(){const [o,r]=await Promise.all([call('/api/admin/overview'),call('/api/admin/posts')]);for(const [id,val] of [['total',o.total],['today',o.today],['pending',o.pending],['sent',o.telegramSent]])document.getElementById(id).textContent=val;const n=document.getElementById('notice');n.textContent=o.telegramConfigured?'تم تهيئة إشعارات تيليجرام.':'أضف TELEGRAM_BOT_TOKEN و TELEGRAM_CHAT_ID في أسرار Cloudflare لتفعيل الإشعارات.';document.getElementById('posts').innerHTML=(r.posts||[]).map(p=>{cache.set(p.id,p);const source=p.source_url?'<div class="source">'+esc(p.source_label)+' · <a href="'+esc(p.source_url)+'" target="_blank" rel="noopener">المصدر</a></div>':'<div class="source">'+esc(p.source_label)+'</div>';const actions=p.status==='pending'?'<button data-copy="'+p.id+'">نسخ النص</button><a class="link secondary" href="${CHANNEL}" target="_blank" rel="noopener">فتح القناة</a><button class="secondary" data-pub="'+p.id+'">تأكيد النشر</button><button class="secondary" data-skip="'+p.id+'">تجاوز</button>':'';const retry=p.telegram_status!=='sent'?'<button class="secondary" data-retry="'+p.id+'">إعادة إشعار تيليجرام</button>':'';return '<article class="post"><div class="badges"><h3>'+esc(p.title)+'</h3><span class="tag">'+esc(p.local_date)+' · '+esc(({morning:'الصباح',midday:'الظهر',evening:'المساء'})[p.slot])+'</span><span class="tag">'+esc(p.status)+'</span><span class="tag">Telegram: '+esc(p.telegram_status)+'</span></div><div class="postbody">'+esc(p.body)+'</div>'+source+'<div class="actions">'+actions+retry+'</div></article>'}).join('')||'<div class="muted">لا توجد منشورات بعد؛ ستظهر عند موعد الجدولة القادم.</div>'}
document.getElementById('form').addEventListener('submit',async e=>{
e.preventDefault();
const b=document.getElementById('loginBtn'),err=document.getElementById('err'),pw=document.getElementById('pw');
b.disabled=true;b.textContent='جارٍ التحقق…';err.textContent='جارٍ الاتصال بخدمة الدخول…';
try{const r=await call('/api/auth/login',{method:'POST',body:JSON.stringify({password:pw.value})});
if(!r.token)throw Error('لم تُرجع الخدمة رمز جلسة صالحًا.');
sessionStorage.setItem(key,r.token);pw.value='';err.textContent='';showApp();await refresh();
}catch(x){err.textContent='تعذّر تسجيل الدخول: '+(x&&x.message?x.message:'خطأ غير معروف');}
finally{b.disabled=false;b.textContent='دخول آمن';}
});
window.addEventListener('error',e=>{const el=document.getElementById('err');if(el)el.textContent='خطأ في تشغيل واجهة الدخول: '+String(e.message||'JavaScript error').slice(0,180)});
window.addEventListener('unhandledrejection',e=>{const el=document.getElementById('err');if(el)el.textContent='خطأ غير معالج: '+String(e.reason&&e.reason.message||e.reason||'').slice(0,180)});document.getElementById('refresh').onclick=()=>refresh().catch(e=>alert(e.message));document.getElementById('logout').onclick=()=>{sessionStorage.removeItem(key);showLogin()};document.getElementById('test').onclick=async()=>{try{const r=await call('/api/admin/test-telegram',{method:'POST',body:'{}'});alert('حالة تيليجرام: '+r.status)}catch(e){alert(e.message)}};
document.getElementById('posts').onclick=async e=>{const b=e.target.closest('button');if(!b)return;try{if(b.dataset.copy){await navigator.clipboard.writeText(textOf(cache.get(b.dataset.copy)));b.textContent='تم النسخ ✓';return}if(b.dataset.pub||b.dataset.skip){const id=b.dataset.pub||b.dataset.skip,status=b.dataset.skip?'skipped':'published';if(status==='published'&&!confirm('هل نشرت النص بالفعل في قناة واتساب؟'))return;await call('/api/admin/action',{method:'POST',body:JSON.stringify({id,status})});await refresh();return}if(b.dataset.retry){const r=await call('/api/admin/retry',{method:'POST',body:JSON.stringify({id:b.dataset.retry})});alert('حالة الإشعار: '+r.status);await refresh()}}catch(x){alert(x.message)}};
if(token()){showApp();refresh().catch(()=>{})}else showLogin();
</script></body></html>`;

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
    context.waitUntil(runSchedule(env,controller.scheduledTime).then(result=>console.log('scheduled_result',JSON.stringify(result))));
  }
};
