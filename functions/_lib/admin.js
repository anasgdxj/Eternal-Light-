const ADMIN_ORIGIN = "https://noor-alabad-admin.pages.dev";
const JSON_HEADERS = {"Content-Type":"application/json; charset=utf-8","Cache-Control":"no-store","X-Content-Type-Options":"nosniff"};

export function corsHeaders(request) {
  const origin = request.headers.get("Origin");
  const headers = {...JSON_HEADERS,"Vary":"Origin"};
  if (origin === ADMIN_ORIGIN) {
    headers["Access-Control-Allow-Origin"] = ADMIN_ORIGIN;
    headers["Access-Control-Allow-Methods"] = "GET, PATCH, OPTIONS";
    headers["Access-Control-Allow-Headers"] = "Authorization, Content-Type, Accept";
    headers["Access-Control-Max-Age"] = "86400";
  }
  return headers;
}

export function jsonResponse(request,data,status=200) {
  return new Response(JSON.stringify(data),{status,headers:corsHeaders(request)});
}

export function optionsResponse(request) {
  const origin = request.headers.get("Origin");
  return new Response(null,{status:origin === ADMIN_ORIGIN ? 204 : 403,headers:corsHeaders(request)});
}

export async function verifyAdmin(request) {
  const authorization = request.headers.get("Authorization") || "";
  const token = authorization.startsWith("Bearer ") ? authorization.slice(7) : "";
  if (!token || token.length > 5000) return {ok:false,status:401};

  try {
    return await verifyWithFirebase(token);
  } catch (_) {
    return {ok:false,status:401};
  }
}

async function verifyWithFirebase(token) {
  // These values are the public Firebase web configuration, not server credentials.
  const key = "AIzaSyC_2IIcMFndYyKhYUWi9ZAuGECR-L5bDxA";
  const project = "noor-forever";
  const identityResponse = await fetch("https://identitytoolkit.googleapis.com/v1/accounts:lookup?key=" + encodeURIComponent(key),{
    method:"POST",
    headers:{"Content-Type":"application/json"},
    body:JSON.stringify({idToken:token})
  });
  if (!identityResponse.ok) return {ok:false,status:401};
  const identity = await identityResponse.json();
  const user = identity.users?.[0];
  if (!user?.localId || !/^[A-Za-z0-9:_-]{1,128}$/.test(user.localId)) return {ok:false,status:401};

  const adminUrl = "https://firestore.googleapis.com/v1/projects/" + encodeURIComponent(project) +
    "/databases/(default)/documents/admins/" + encodeURIComponent(user.localId);
  const adminResponse = await fetch(adminUrl,{headers:{Authorization:"Bearer " + token}});
  if (!adminResponse.ok) return {ok:false,status:403};
  const adminDocument = await adminResponse.json();
  if (adminDocument.fields?.enabled?.booleanValue !== true) return {ok:false,status:403};
  return {ok:true,uid:user.localId};
}
