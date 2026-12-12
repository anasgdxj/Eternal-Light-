const ADMIN_ORIGIN = "https://noor-alabad-admin.pages.dev";

function responseHeaders(request) {
  const origin = request.headers.get("Origin");
  const headers = {
    "Content-Type": "application/json; charset=utf-8",
    "Cache-Control": "public, max-age=30, s-maxage=30",
    "X-Content-Type-Options": "nosniff",
    "Vary": "Origin"
  };
  if (origin === ADMIN_ORIGIN) {
    headers["Access-Control-Allow-Origin"] = ADMIN_ORIGIN;
  }
  return headers;
}

export async function onRequestGet({ request, env }) {
  const headers = responseHeaders(request);
  if (!env.SITE_DB) {
    return new Response(
      JSON.stringify({ error: "Statistics are temporarily unavailable." }),
      { status: 503, headers }
    );
  }

  try {
    const [downloads, aggregate, distribution, recent] = await Promise.all([
      env.SITE_DB
        .prepare("SELECT value FROM site_metrics WHERE metric = ?")
        .bind("apk_downloads")
        .first(),
      env.SITE_DB
        .prepare("SELECT COUNT(*) AS count, AVG(rating) AS average FROM site_reviews WHERE status = ?")
        .bind("approved")
        .first(),
      env.SITE_DB
        .prepare("SELECT rating, COUNT(*) AS count FROM site_reviews WHERE status = ? GROUP BY rating")
        .bind("approved")
        .all(),
      env.SITE_DB
        .prepare("SELECT display_name, rating, comment, created_at FROM site_reviews WHERE status = ? ORDER BY created_at DESC LIMIT 12")
        .bind("approved")
        .all()
    ]);

    const breakdown = { 5: 0, 4: 0, 3: 0, 2: 0, 1: 0 };
    for (const row of distribution.results || []) {
      const star = Number(row.rating);
      if (star >= 1 && star <= 5) {
        breakdown[star] = Number(row.count || 0);
      }
    }

    return new Response(
      JSON.stringify({
        downloads: Number(downloads?.value || 0),
        ratingCount: Number(aggregate?.count || 0),
        ratingAverage:
          aggregate?.average == null
            ? null
            : Math.round(Number(aggregate.average) * 10) / 10,
        breakdown,
        reviews: (recent.results || []).map(item => ({
          name: item.display_name,
          rating: Number(item.rating),
          comment: item.comment,
          createdAt: item.created_at
        }))
      }),
      { status: 200, headers }
    );
  } catch (error) {
    console.error("Public site stats query failed.", error);
    return new Response(
      JSON.stringify({ error: "Statistics are temporarily unavailable." }),
      { status: 503, headers }
    );
  }
}
