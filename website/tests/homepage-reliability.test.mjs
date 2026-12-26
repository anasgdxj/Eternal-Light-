import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const html = readFileSync("website/index.html", "utf8");

function blockBetween(start, end) {
  const startAt = html.indexOf(start);
  assert.notEqual(startAt, -1, "Missing block start: " + start);
  const endAt = html.indexOf(end, startAt + start.length);
  assert.notEqual(endAt, -1, "Missing block end: " + end);
  return html.slice(startAt, endAt);
}

test("homepage downloads the published signed APK instead of showing a dead-end toast", () => {
  const download = blockBetween("function startApkDownload", "function openPrivacyModal");
  assert.match(download, /new URL\('\/downloads\/app-release\.apk', window\.location\.origin\)/);
  assert.match(download, /link\.click\(\)/);
  assert.match(download, /closeDownloadModal\(\)/);
  assert.doesNotMatch(download, /رابط ملف APK غير موجود/);
});

test("tasbih remains interactive when localStorage is blocked or contains invalid values", () => {
  const storage = blockBetween("function readTasbihNumber", "const RING_CIRCUMFERENCE");
  assert.match(storage, /try\s*\{/);
  assert.match(storage, /catch\s*\(_\)/);
  assert.match(storage, /Number\.isFinite\(value\)/);
  const save = blockBetween("function saveAndSyncTasbih", "function changePrayerCity");
  assert.match(save, /persistTasbihState\(\)/);
});

test("feedback text is inserted as text, not interpreted as HTML", () => {
  const reviews = blockBetween("function renderReviews", "function handleFeedbackSubmit");
  assert.match(reviews, /message\.textContent\s*=\s*String\(rev\.comment\s*\|\|\s*''\)/);
  assert.doesNotMatch(reviews, /\$\{rev\.text\}/);
});

test("copy action has a checked secure clipboard path and legacy fallback", () => {
  const clipboard = blockBetween("async function copyStringToClipboard", "function copyShareLink");
  assert.match(clipboard, /navigator\.clipboard\?\.writeText/);
  assert.match(clipboard, /document\.execCommand\('copy'\)\s*===\s*true/);
  assert.match(clipboard, /if\s*\(!copied\)\s*throw/);
  assert.match(clipboard, /finally\s*\{/);
});

test("visual effects degrade gracefully when Canvas or IntersectionObserver is unavailable", () => {
  assert.match(html, /canvas\?\.getContext\?\.\('2d'\)\s*\|\|\s*null/);
  assert.match(html, /if\s*\(!canvas\s*\|\|\s*!ctx\)\s*return/);
  const reveal = blockBetween("function initScrollReveals", "window.addEventListener('keydown'");
  assert.match(reveal, /if\s*\(!\('IntersectionObserver'\s+in\s+window\)\)/);
  assert.match(reveal, /revealElements\.forEach\(el\s*=>\s*el\.classList\.add\('is-visible'\)\)/);
});

test("homepage defers initialization until DOM is ready, not the full window load", () => {
  assert.match(html, /document\.addEventListener\('DOMContentLoaded', initializeHomepage, \{ once: true \}\)/);
  assert.doesNotMatch(html, /window\.onload\s*=\s*function/);
});

test("background animation pauses while hidden and scroll work is frame-throttled", () => {
  assert.match(html, /document\.addEventListener\('visibilitychange'/);
  assert.match(html, /if \(document\.hidden\)[\s\S]*?cancelAnimationFrame\(canvasFrame\)/);
  const scroll = blockBetween("let scrollUpdateFrame = 0", "function initScrollReveals");
  assert.match(scroll, /requestAnimationFrame\(/);
  assert.match(scroll, /if \(scrollUpdateFrame\) return/);
});


test("homepage community panel is connected to the live stats and review APIs", () => {
  assert.match(html, /id="rating-average"/);
  assert.match(html, /id="rating-count"/);
  assert.match(html, /id="download-count"/);
  assert.match(html, /id="feedback-items-container"/);
  assert.match(html, /fetch\('\/api\/site-stats'/);
  assert.match(html, /fetch\('\/api\/reviews'/);
  assert.match(html, /homeText\('status\.reviewReceived'/);
  assert.doesNotMatch(html, /userReviews\.unshift\(/);
});

test("public statistics API uses same-origin Pages routing and approved D1 records", () => {
  const api = readFileSync("functions/api/site-stats.js", "utf8");
  assert.match(api, /if \(!env\.SITE_DB\)/);
  assert.match(api, /status: 503/);
  assert.match(api, /SELECT value FROM sakina_site_metrics/);
  assert.match(api, /FROM sakina_site_reviews WHERE status = \?/);
  assert.doesNotMatch(api, /FROM site_reviews WHERE status = \?/);
  assert.match(api, /WHERE status = \?/);
  assert.match(api, /\.bind\("approved"\)/);
  assert.match(api, /Cache-Control.*public, max-age=30/);
  assert.doesNotMatch(api, /Access-Control-Allow-Origin/);
});


test("Sakina review submissions and moderation never touch archived Noor reviews", () => {
  const submit = readFileSync("functions/api/reviews.js", "utf8");
  const list = readFileSync("functions/api/admin/reviews.js", "utf8");
  const moderate = readFileSync("functions/api/admin/reviews/[id].js", "utf8");
  assert.match(submit, /INSERT INTO sakina_site_reviews/);
  assert.match(list, /FROM sakina_site_reviews/);
  assert.match(moderate, /UPDATE sakina_site_reviews/);
  for (const source of [submit, list, moderate]) {
    assert.doesNotMatch(source, /(?:INSERT INTO|FROM|UPDATE) site_reviews\\b/);
  }
});
