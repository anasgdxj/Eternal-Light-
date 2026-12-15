interface D1PreparedStatement {
  bind(...values: unknown[]): D1PreparedStatement;
  first<T = Record<string, unknown>>(): Promise<T | null>;
  all<T = Record<string, unknown>>(): Promise<{ results?: T[] }>;
}
interface D1Database {
  prepare(query: string): D1PreparedStatement;
}
interface Env {
  SITE_DB?: D1Database;
}
interface PagesFunctionContext<E> {
  env: E;
}
type PagesFunction<E> = (context: PagesFunctionContext<E>) => Response | Promise<Response>;
interface DownloadMetricRow { value: number | string | null; }
interface ReviewAggregateRow { count: number | string | null; average: number | string | null; }
interface RatingDistributionRow { rating: number | string; count: number | string | null; }
interface PublicReviewRow {
  display_name: string;
  rating: number | string;
  comment: string;
  created_at: string;
}
const headers: HeadersInit = {
  "Content-Type": "application/json; charset=utf-8",
  "Cache-Control": "public, max-age=30, s-maxage=30",
  "X-Content-Type-Options": "nosniff",
};
function jsonResponse(payload: Record<string, unknown>, status: number): Response {
  return new Response(JSON.stringify(payload), { status, headers });
}
export const onRequestGet: PagesFunction<Env> = async ({ env }) => {
  const db = env.SITE_DB;
  if (!db) {
    return jsonResponse({ error: "Statistics are temporarily unavailable." }, 503);
  }
  try {
    const [downloads, aggregate, distribution, recent] = await Promise.all([
      db.prepare("SELECT value FROM site_metrics WHERE metric = ?")
        .bind("apk_downloads").first<DownloadMetricRow>(),
      env.SITE_DB.prepare("SELECT COUNT(*) AS count, AVG(rating) AS average FROM site_reviews WHERE status = ?")
        .bind("approved").first<ReviewAggregateRow>(),
      env.SITE_DB.prepare("SELECT rating, COUNT(*) AS count FROM site_reviews WHERE status = ? GROUP BY rating")
        .bind("approved").all<RatingDistributionRow>(),
      env.SITE_DB.prepare("SELECT display_name, rating, comment, created_at FROM site_reviews WHERE status = ? ORDER BY created_at DESC LIMIT 12")
        .bind("approved").all<PublicReviewRow>(),
    ]);
    const breakdown: Record<number, number> = { 5: 0, 4: 0, 3: 0, 2: 0, 1: 0 };
    for (const row of distribution.results ?? []) {
      const star = Number(row.rating);
      if (Number.isInteger(star) && star >= 1 && star <= 5) {
        breakdown[star] = Number(row.count ?? 0);
      }
    }
    return jsonResponse({
      downloads: Number(downloads?.value ?? 0),
      ratingCount: Number(aggregate?.count ?? 0),
      ratingAverage: aggregate?.average == null
        ? null
        : Math.round(Number(aggregate.average) * 10) / 10,
      breakdown,
      reviews: (recent.results ?? []).map((item) => ({
        name: item.display_name,
        rating: Number(item.rating),
        comment: item.comment,
        createdAt: item.created_at,
      })),
    }, 200);
  } catch (error: unknown) {
    console.error("Public site stats query failed.", error);
    return jsonResponse({ error: "Statistics are temporarily unavailable." }, 503);
  }
};
