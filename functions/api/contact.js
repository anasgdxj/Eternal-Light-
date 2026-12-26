import { publicJsonResponse, publicOptionsResponse } from "../_lib/admin.js";

const MAX_BODY_BYTES = 12_000;
const RATE_WINDOW_MINUTES = 15;
const RATE_LIMIT = 3;

const cleanText = (value, max, multiline = false) => {
  const source = String(value || "");
  const filtered = multiline
    ? source.replace(/[\u0000-\u0008\u000b\u000c\u000e-\u001f\u007f<>]/g, " ")
    : source.replace(/[\u0000-\u001f\u007f<>]/g, " ");
  return filtered.replace(/[ \t]+/g, " ").trim().slice(0, max);
};

async function hashIp(value) {
  const bytes = new TextEncoder().encode(value || "unknown");
  const digest = await crypto.subtle.digest("SHA-256", bytes);
  return [...new Uint8Array(digest)].map(byte => byte.toString(16).padStart(2, "0")).join("");
}

export function onRequestOptions({ request }) {
  return publicOptionsResponse(request, "POST, OPTIONS");
}

export async function onRequestPost({ request, env }) {
  if (!env.SITE_DB) return publicJsonResponse(request, { error: "خدمة التواصل غير متاحة مؤقتاً." }, 503, "POST, OPTIONS");

  const origin = request.headers.get("Origin");
  if (origin && origin !== new URL(request.url).origin) {
    return publicJsonResponse(request, { error: "مصدر الطلب غير مسموح." }, 403, "POST, OPTIONS");
  }

  const contentType = request.headers.get("content-type") || "";
  if (!contentType.toLowerCase().includes("application/json")) {
    return publicJsonResponse(request, { error: "صيغة الطلب غير صحيحة." }, 415, "POST, OPTIONS");
  }

  const declaredLength = Number(request.headers.get("content-length") || 0);
  if (Number.isFinite(declaredLength) && declaredLength > MAX_BODY_BYTES) {
    return publicJsonResponse(request, { error: "حجم الرسالة أكبر من المسموح." }, 413, "POST, OPTIONS");
  }

  let payload;
  try {
    const raw = await request.text();
    if (new TextEncoder().encode(raw).byteLength > MAX_BODY_BYTES) {
      return publicJsonResponse(request, { error: "حجم الرسالة أكبر من المسموح." }, 413, "POST, OPTIONS");
    }
    payload = JSON.parse(raw);
  } catch {
    return publicJsonResponse(request, { error: "تعذر قراءة الرسالة." }, 400, "POST, OPTIONS");
  }

  if (!payload || typeof payload !== "object" || Array.isArray(payload)) {
    return publicJsonResponse(request, { error: "بيانات الرسالة غير صالحة." }, 400, "POST, OPTIONS");
  }

  if (typeof payload.website === "string" && payload.website.trim()) {
    return publicJsonResponse(request, { ok: true, message: "تم استلام رسالتك." }, 202, "POST, OPTIONS");
  }

  const name = cleanText(payload.name, 80);
  const email = cleanText(payload.email, 160).toLowerCase();
  const subject = cleanText(payload.subject, 120);
  const message = cleanText(payload.message, 4000, true);

  if (name.length < 2) return publicJsonResponse(request, { error: "يرجى إدخال اسم صحيح." }, 400, "POST, OPTIONS");
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/.test(email)) return publicJsonResponse(request, { error: "يرجى إدخال بريد إلكتروني صحيح." }, 400, "POST, OPTIONS");
  if (subject.length < 3) return publicJsonResponse(request, { error: "يرجى كتابة موضوع للرسالة." }, 400, "POST, OPTIONS");
  if (message.length < 20) return publicJsonResponse(request, { error: "اكتب رسالة لا تقل عن 20 حرفاً." }, 400, "POST, OPTIONS");

  const ipDigest = await hashIp(request.headers.get("CF-Connecting-IP") || "unknown");
  const id = crypto.randomUUID();
  const createdAt = new Date().toISOString();

  try {
    const recent = await env.SITE_DB.prepare(
      "SELECT COUNT(*) AS total FROM sakina_site_contact_messages WHERE ip_digest = ? AND julianday(created_at) >= julianday('now', ?)"
    ).bind(ipDigest, "-" + RATE_WINDOW_MINUTES + " minutes").first();

    if (Number(recent?.total || 0) >= RATE_LIMIT) {
      return publicJsonResponse(request, { error: "وصلت إلى حد الرسائل المؤقت. حاول بعد قليل." }, 429, "POST, OPTIONS");
    }

    await env.SITE_DB.prepare(
      "INSERT INTO sakina_site_contact_messages (id, name, email, subject, message, created_at, status, ip_digest) VALUES (?, ?, ?, ?, ?, ?, 'NEW', ?)"
    ).bind(id, name, email, subject, message, createdAt, ipDigest).run();

    return publicJsonResponse(request, { ok: true, message: "وصلت رسالتك بنجاح. شكراً لتواصلك مع سكينة." }, 202, "POST, OPTIONS");
  } catch (error) {
    console.error("Sakina contact submission failed.", error);
    return publicJsonResponse(request, { error: "تعذر حفظ الرسالة حالياً. حاول مرة أخرى لاحقاً." }, 503, "POST, OPTIONS");
  }
}
