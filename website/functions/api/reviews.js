const jsonHeaders = {"Content-Type":"application/json; charset=utf-8","Cache-Control":"no-store","X-Content-Type-Options":"nosniff"};
const reply = (data,status) => new Response(JSON.stringify(data), {status,headers:jsonHeaders});

export async function onRequestPost({request,env}) {
  if (!env.SITE_DB) return reply({error:"خدمة التقييمات غير متاحة مؤقتاً."},503);
  const contentType = request.headers.get("content-type") || "";
  if (!contentType.includes("application/json")) return reply({error:"صيغة الطلب غير صحيحة."},415);

  let payload;
  try {
    payload = await request.json();
  } catch (_) {
    return reply({error:"تعذر قراءة التقييم."},400);
  }

  // Honeypot: silently accept bot submissions without storing them.
  if (typeof payload.company === "string" && payload.company.trim()) {
    return reply({ok:true,message:"تم استلام التقييم."},202);
  }

  const rating = Number(payload.rating);
  const name = String(payload.name || "").replace(/[\u0000-\u001f\u007f<>]/g,"").trim().slice(0,32);
  const comment = String(payload.comment || "").replace(/[\u0000-\u0008\u000b\u000c\u000e-\u001f\u007f<>]/g," ").replace(/\s+/g," ").trim().slice(0,400);
  if (!Number.isInteger(rating) || rating < 1 || rating > 5) return reply({error:"اختر تقييماً من نجمة إلى خمس نجوم."},400);
  if (comment.length < 12 || comment.length > 400) return reply({error:"يجب أن يتراوح التعليق بين 12 و400 حرف."},400);

  const id = crypto.randomUUID();
  const displayName = name || "زائر نُور الأَبَد";
  const createdAt = new Date().toISOString();
  try {
    await env.SITE_DB.prepare(
      "INSERT INTO site_reviews (id, display_name, rating, comment, status, created_at) VALUES (?, ?, ?, ?, 'pending', ?)"
    ).bind(id,displayName,rating,comment,createdAt).run();
    return reply({ok:true,message:"وصل تقييمك، وسيظهر بعد المراجعة."},202);
  } catch (error) {
    console.error("Review submission failed.", error);
    return reply({error:"تعذر حفظ التقييم حالياً. حاول مرة أخرى لاحقاً."},503);
  }
}
