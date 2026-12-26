import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const read = path => readFileSync(path, "utf8");
const home = read("website/index.html");
const themeCss = read("website/sakina-home.css");
const themeJs = read("website/sakina-home.js");
const dashboard = read("website/dashboard/index.html");

test("Sakina homepage carries the Sanctuary Light identity", () => {
  assert.match(home, /سَكِينَة/);
  assert.match(home, /ضوء المحراب/);
  assert.match(home, /sakina-home\.css/);
  assert.match(home, /sakina-home\.js/);
});

test("primary navigation exposes exactly the three Sakina worlds", () => {
  const start = home.indexOf('<nav class="primary-nav"');
  const end = home.indexOf("</nav>", start);
  assert.notEqual(start, -1);
  assert.notEqual(end, -1);
  const nav = home.slice(start, end);
  for (const id of ["#mushaf", "#wird", "#prayer"]) assert.match(nav, new RegExp('href="' + id.replace("#", "\\#") + '"'));
  assert.equal((nav.match(/<a\s/g) || []).length, 3);
});

test("automatic time palette and manual appearance modes are wired", () => {
  for (const period of ["dawn", "morning", "day", "sunset", "night", "tahajjud"]) {
    assert.match(themeCss, new RegExp('data-sakina-time="' + period + '"'));
  }
  assert.match(themeCss, /data-sakina-theme="dark"/);
  assert.match(themeCss, /data-sakina-theme="light"/);
  assert.match(themeJs, /localStorage\.getItem\("sakina-theme-mode"\)/);
  assert.match(themeJs, /mode==="auto"\?"dark":mode==="dark"\?"light":"auto"/);
});

test("private dashboard has noindex and uses the Sakina preview skin", () => {
  assert.match(dashboard, /name="robots" content="noindex,nofollow"/);
  assert.match(dashboard, /sakina-admin\.css/);
  assert.match(dashboard, /src="\.\/admin\.js"/);
});

test("public review APIs read and write only Sakina review tables", () => {
  const stats = read("functions/api/site-stats.js");
  const submit = read("functions/api/reviews.js");
  const list = read("functions/api/admin/reviews.js");
  const moderate = read("functions/api/admin/reviews/[id].js");
  assert.match(stats, /FROM sakina_site_reviews/);
  assert.match(stats, /FROM sakina_site_metrics/);
  assert.match(submit, /INSERT INTO sakina_site_reviews/);
  assert.match(list, /FROM sakina_site_reviews/);
  assert.match(moderate, /UPDATE sakina_site_reviews/);
  for (const source of [stats, submit, list, moderate]) {
    assert.doesNotMatch(source, /(?:INSERT INTO|FROM|UPDATE) site_reviews\\b/);
  }
});

test("local pending review storage is isolated from the Noor site", () => {
  const reviews = read("website/site-reviews.js");
  assert.match(reviews, /sakina-pending-review-v1/);
  assert.doesNotMatch(reviews, /noor-pending-review-v1/);
});


test("Sakina release pages never distribute the archived Noor APK", () => {
  const pricing = read("website/pricing/index.html");
  const privacy = read("website/privacy/index.html");
  const release = read("website/download/index.html");
  for (const source of [pricing, privacy]) {
    assert.doesNotMatch(source, /noor-alabad\\.pages\\.dev\\/downloads\\/app-release\\.apk/);
    assert.doesNotMatch(source, /com\\.aistudio\\.nooralabad\\.qmrkzt/);
    assert.match(source, /href="\\/download\\/"/);
  }
  assert.match(release, /لم يصدر بعد/);
  assert.doesNotMatch(release, /downloads\\/app-release\\.apk/);
});


test("Sakina admin does not present Noor Firebase installations as Sakina analytics", () => {
  const admin = read("dashboard/admin.js");
  const previewAdmin = read("website/dashboard/admin.js");
  assert.equal(previewAdmin, admin);
  assert.doesNotMatch(admin, /collection\\(db, ["']installations["']\\)/);
  assert.doesNotMatch(admin, /collection\\(db, ["']usage_events["']\\)/);
  assert.match(admin, /لا نعرض أرقام نور القديمة/);
  assert.match(admin, /refreshPendingReviews\\(\\)/);
});
