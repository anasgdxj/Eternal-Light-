// Do not allow isolated preview hosts to be indexed as the official website.
export async function onRequest(context) {
  const response = await context.next();
  const hostname = new URL(context.request.url).hostname.toLowerCase();
  const isPreviewHost =
    hostname === "noor-alabad-preview.pages.dev" ||
    hostname.endsWith(".noor-alabad-preview.pages.dev");

  if (!isPreviewHost) return response;

  const headers = new Headers(response.headers);
  headers.set("X-Robots-Tag", "noindex, nofollow");
  return new Response(response.body, {
    status: response.status,
    statusText: response.statusText,
    headers
  });
}
