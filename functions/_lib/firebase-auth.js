const JWKS_URL = "https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com";
let cachedJwks = null;
let cachedJwksExpiresAt = 0;

function decodeBase64Url(value) {
  const normalized = value.replace(/-/g, "+").replace(/_/g, "/");
  const padded = normalized + "=".repeat((4 - (normalized.length % 4)) % 4);
  const binary = atob(padded);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i += 1) bytes[i] = binary.charCodeAt(i);
  return bytes;
}

function decodeJsonPart(value) {
  return JSON.parse(new TextDecoder().decode(decodeBase64Url(value)));
}

async function getJwks(forceRefresh = false) {
  if (!forceRefresh && cachedJwks && Date.now() < cachedJwksExpiresAt) return cachedJwks;

  const response = await fetch(JWKS_URL, {
    headers: { Accept: "application/json" }
  });

  if (!response.ok) throw new Error("Firebase signing keys are unavailable");

  const data = await response.json();
  if (!Array.isArray(data.keys) || data.keys.length === 0) {
    throw new Error("Firebase signing keys response is invalid");
  }

  const cacheControl = response.headers.get("Cache-Control") || "";
  const maxAgeMatch = cacheControl.match(/(?:^|,)\s*max-age=(\d+)/i);
  const maxAgeSeconds = maxAgeMatch ? Number(maxAgeMatch[1]) : 3600;
  cachedJwks = data;
  cachedJwksExpiresAt = Date.now() + Math.max(0, maxAgeSeconds) * 1000;
  return data;
}

function unauthorized(message = "Authentication required") {
  return new Response(JSON.stringify({ error: message }), {
    status: 401,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      "Cache-Control": "no-store"
    }
  });
}

export async function verifyFirebaseRequest(request, projectId) {
  if (!projectId || typeof projectId !== "string") {
    return {
      response: new Response(JSON.stringify({ error: "Authentication service is not configured" }), {
        status: 503,
        headers: {
          "Content-Type": "application/json; charset=utf-8",
          "Cache-Control": "no-store"
        }
      })
    };
  }

  const authorization = request.headers.get("Authorization") || "";
  const match = authorization.match(/^Bearer\s+([^\s]+)$/i);
  if (!match) return { response: unauthorized() };

  const token = match[1];
  const parts = token.split(".");
  if (parts.length !== 3) return { response: unauthorized("Invalid identity token") };

  let header;
  let claims;
  let signature;

  try {
    header = decodeJsonPart(parts[0]);
    claims = decodeJsonPart(parts[1]);
    signature = decodeBase64Url(parts[2]);
  } catch {
    return { response: unauthorized("Invalid identity token") };
  }

  if (header.alg !== "RS256" || typeof header.kid !== "string") {
    return { response: unauthorized("Unsupported identity token") };
  }

  const now = Math.floor(Date.now() / 1000);
  const issuer = `https://securetoken.google.com/${projectId}`;

  if (
    claims.aud !== projectId ||
    claims.iss !== issuer ||
    typeof claims.sub !== "string" ||
    claims.sub.length < 1 ||
    claims.sub.length > 128 ||
    typeof claims.exp !== "number" ||
    typeof claims.iat !== "number" ||
    typeof claims.auth_time !== "number" ||
    claims.exp <= now ||
    claims.iat > now ||
    claims.auth_time > now ||
    claims.auth_time > claims.iat ||
    (typeof claims.nbf === "number" && claims.nbf > now + 60)
  ) {
    return { response: unauthorized("Expired or invalid identity token") };
  }

  let jwks;
  try {
    jwks = await getJwks();
  } catch {
    return {
      response: new Response(JSON.stringify({ error: "Authentication service unavailable" }), {
        status: 503,
        headers: {
          "Content-Type": "application/json; charset=utf-8",
          "Cache-Control": "no-store"
        }
      })
    };
  }

  let jwk = jwks.keys.find((key) => key.kid === header.kid && key.kty === "RSA");
  if (!jwk) {
    try {
      jwks = await getJwks(true);
      jwk = jwks.keys.find((key) => key.kid === header.kid && key.kty === "RSA");
    } catch {
      return {
        response: new Response(JSON.stringify({ error: "Authentication service unavailable" }), {
          status: 503,
          headers: {
            "Content-Type": "application/json; charset=utf-8",
            "Cache-Control": "no-store"
          }
        })
      };
    }
  }
  if (!jwk) return { response: unauthorized("Unknown signing key") };

  try {
    const publicKey = await crypto.subtle.importKey(
      "jwk",
      jwk,
      { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
      false,
      ["verify"]
    );

    const signedData = new TextEncoder().encode(`${parts[0]}.${parts[1]}`);
    const valid = await crypto.subtle.verify(
      { name: "RSASSA-PKCS1-v1_5" },
      publicKey,
      signature,
      signedData
    );

    if (!valid) return { response: unauthorized("Invalid identity token signature") };
  } catch {
    return { response: unauthorized("Identity token verification failed") };
  }

  return { uid: claims.sub, claims };
}

export function jsonResponse(data, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      "Cache-Control": "no-store",
      "X-Content-Type-Options": "nosniff"
    }
  });
}
