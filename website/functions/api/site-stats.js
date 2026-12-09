const headers = {
  "Content-Type": "application/json; charset=utf-8",
  "Cache-Control": "public, max-age=30, s-maxage=30",
  "X-Content-Type-Options": "nosniff"
};

export async function onRequestGet({env}) {
  if (!env.SITE_DB) {
    return new Response(JSON.stringify({error:"Statistics are temporarily unavailable."}), {status:503,headers});
  }
  try {
    const [downloads, aggregate, recent] = await Promise.all([
      env.SITE_DB.prepare("SELECT value FROM site_metrics WHERE metric = ?").bind("apk_downloads").first(),
      env.SITE_DB.prepare("SELECT COUNT(*) AS count, AVG(rating) AS average FROM site_reviews WHERE status = ?").bind("approved").first(),
      env.SITE_DB.prepare("SELECT display_name, rating, comment, created_at FROM site_reviews WHERE status = ? ORDER BY created_at DESC LIMIT 3").bind("approved").all()
    ]);
    return new Response(JSON.stringify({
      downloads: Number(downloads?.value || 0),
      ratingCount: Number(aggregate?.count || 0),
      ratingAverage: aggregate?.average == null ? null : Math.round(Number(aggregate.average) * 10) / 10,
      reviews: (recent.results || []).map(item => ({
        name: item.display_name,
        rating: Number(item.rating),
        comment: item.comment,
        createdAt: item.created_at
      }))
    }), {status:200,headers});
  } catch (error) {
    console.error("Public site stats query failed.", error);
    return new Response(JSON.stringify({error:"Statistics are temporarily unavailable."}), {status:503,headers});
  }
}
