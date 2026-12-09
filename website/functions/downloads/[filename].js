export async function onRequest(context) {
  const request = context.request;
  const response = await context.next();
  const filename = context.params?.filename;
  if (filename === "app-release.apk" && request.method === "GET" && response.status === 200 && context.env.SITE_DB) {
    const write = context.env.SITE_DB.prepare(
      "UPDATE site_metrics SET value = value + 1 WHERE metric = ?"
    ).bind("apk_downloads").run();
    context.waitUntil(write.catch(error => console.error("APK download counter update failed.",error)));
  }
  return response;
}
