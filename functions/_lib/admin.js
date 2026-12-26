const ADMIN_ORIGIN = "https://noor-alabad-admin.pages.dev";
const PUBLIC_ORIGIN = "https://noor-alabad.pages.dev";

const JSON_HEADERS = {
  "Content-Type": "application/json; charset=utf-8",
  "Cache-Control": "no-store",
  "X-Content-Type-Options": "nosniff"
};

export function adminCorsHeaders(request, methods = "GET, POST, PATCH, OPTIONS") {
  const origin = request.headers.get("Origin");
  const headers = { ...JSON_HEADERS, Vary: "Origin" };
  if (origin === ADMIN_ORIGIN || origin === PUBLIC_ORIGIN) {
    headers["Access-Control-Allow-Origin"] = ADMIN_ORIGIN;
    headers["Access-Control-Allow-Methods"] = methods;
    headers["Access-Control-Allow-Headers"] = "Authorization, Content-Type, Accept";
    headers["Access-Control-Max-Age"] = "86400";
  }
  return headers;
}

export function publicUserCorsHeaders(request, methods = "GET, POST, PUT, OPTIONS") {
  const origin = request.headers.get("Origin");
  const headers = { ...JSON_HEADERS, Vary: "Origin" };
  if (origin === PUBLIC_ORIGIN) {
    headers["Access-Control-Allow-Origin"] = PUBLIC_ORIGIN;
    headers["Access-Control-Allow-Methods"] = methods;
    headers["Access-Control-Allow-Headers"] = "Authorization, Content-Type, Accept";
    headers["Access-Control-Max-Age"] = "86400";
  }
  return headers;
}

// Preserved backward-compatible alias used by existing admin review endpoints.
export function corsHeaders(request) {
  return adminCorsHeaders(request, "GET, PATCH, OPTIONS");
}

export function jsonResponse(request, data, status = 200, methods = "GET, POST, PATCH, OPTIONS") {
  return new Response(JSON.stringify(data), {
    status,
    headers: adminCorsHeaders(request, methods)
  });
}

export function publicJsonResponse(request, data, status = 200, methods = "GET, POST, PUT, OPTIONS") {
  return new Response(JSON.stringify(data), {
    status,
    headers: publicUserCorsHeaders(request, methods)
  });
}

export function optionsResponse(request, methods = "GET, PATCH, OPTIONS") {
  const origin = request.headers.get("Origin");
  return new Response(null, {
    status: origin === ADMIN_ORIGIN || origin === PUBLIC_ORIGIN ? 204 : 403,
    headers: adminCorsHeaders(request, methods)
  });
}

export function publicOptionsResponse(request, methods = "GET, POST, PUT, OPTIONS") {
  const origin = request.headers.get("Origin");
  const allowed = !origin || origin === PUBLIC_ORIGIN;
  return new Response(null, {
    status: allowed ? 204 : 403,
    headers: publicUserCorsHeaders(request, methods)
  });
}

export function extractBearerToken(request) {
  const authorization = request.headers.get("Authorization") || "";
  const token = authorization.startsWith("Bearer ") ? authorization.slice(7).trim() : "";
  if (!token || token.length > 5000) return "";
  return token;
}

/**
 * Verifies a Firebase ID token against Firebase Identity Toolkit (live revocation/disabled check).
 * Rejects anonymous sessions for user account / membership routes unless explicitly permitted.
 */
export async function verifyFirebaseUser(request, env = {}, options = {}) {
  const token = extractBearerToken(request);
  if (!token) return { ok: false, status: 401, error: "يرجى تسجيل الدخول للمتابعة." };

  if (typeof env?.__TEST_AUTH_VERIFIER === "function") {
    return await env.__TEST_AUTH_VERIFIER(token, options);
  }

  try {
    // Public Firebase Web API key (not a server credential).
    const key = env?.FIREBASE_WEB_API_KEY || "AIzaSyC_2IIcMFndYyKhYUWi9ZAuGECR-L5bDxA";
    const identityResponse = await fetch(
      "https://identitytoolkit.googleapis.com/v1/accounts:lookup?key=" + encodeURIComponent(key),
      {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ idToken: token })
      }
    );
    if (!identityResponse.ok) {
      return { ok: false, status: 401, error: "انتهت صلاحية الجلسة أو تعذر التحقق من الهوية." };
    }
    const identity = await identityResponse.json();
    const user = identity.users?.[0];
    if (!user?.localId || !/^[A-Za-z0-9:_-]{1,128}$/.test(user.localId)) {
      return { ok: false, status: 401, error: "هوية المستخدم غير صالحة." };
    }
    if (user.disabled === true) {
      return { ok: false, status: 403, error: "هذا الحساب معطّل من الإدارة." };
    }

    const providers = Array.isArray(user.providerUserInfo) ? user.providerUserInfo : [];
    const isAnonymous = providers.length === 0 && !user.email;
    if (options.disallowAnonymous !== false && isAnonymous) {
      return { ok: false, status: 401, error: "الرجاء تسجيل الدخول بحساب مسجّل بالبريد الإلكتروني." };
    }

    return {
      ok: true,
      token,
      uid: user.localId,
      email: typeof user.email === "string" ? user.email.trim().toLowerCase() : null,
      displayName: typeof user.displayName === "string" ? user.displayName.trim().slice(0, 80) : null,
      emailVerified: user.emailVerified === true
    };
  } catch (_) {
    return { ok: false, status: 401, error: "تعذر التحقق من جلسة المستخدم." };
  }
}

export async function verifyAdmin(request, env = {}) {
  const token = extractBearerToken(request);
  if (!token) return { ok: false, status: 401 };

  if (typeof env?.__TEST_ADMIN_VERIFIER === "function") {
    return await env.__TEST_ADMIN_VERIFIER(token);
  }

  try {
    const authResult = await verifyFirebaseUser(request, env, { disallowAnonymous: true });
    if (!authResult.ok) return { ok: false, status: authResult.status };

    const project = env?.FIREBASE_PROJECT_ID || "noor-forever";
    const adminUrl =
      "https://firestore.googleapis.com/v1/projects/" +
      encodeURIComponent(project) +
      "/databases/(default)/documents/admins/" +
      encodeURIComponent(authResult.uid);
    const adminResponse = await fetch(adminUrl, {
      headers: { Authorization: "Bearer " + token }
    });
    if (!adminResponse.ok) return { ok: false, status: 403 };
    const adminDocument = await adminResponse.json();
    if (adminDocument.fields?.enabled?.booleanValue !== true) {
      return { ok: false, status: 403 };
    }
    return { ok: true, uid: authResult.uid, email: authResult.email };
  } catch (_) {
    return { ok: false, status: 401 };
  }
}
