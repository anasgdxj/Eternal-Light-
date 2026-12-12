import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync, existsSync } from "node:fs";
import { dirname, resolve } from "node:path";

const pages = [
  ["tools/index.html", "../eased-adaptation.css"],
  ["tools/prayer-times/index.html", "../../eased-adaptation.css"],
  ["tools/qibla/index.html", "../../eased-adaptation.css"],
  ["tools/tasbih/index.html", "../../eased-adaptation.css"],
  ["verses/index.html", "/eased-adaptation.css"],
  ["verses/kursi/index.html", "/eased-adaptation.css"],
  ["verses/ikhlas/index.html", "/eased-adaptation.css"],
  ["verses/falaq/index.html", "/eased-adaptation.css"],
  ["verses/nas/index.html", "/eased-adaptation.css"],
  ["tv/index.html", "../eased-adaptation.css"],
  ["privacy/index.html", "../eased-adaptation.css"]
];
const read = (path) => readFileSync(resolve("website", path), "utf8");

test("Eased adaptation stylesheet is loaded on all public site page families", () => {
  for (const [pagePath, expectedHref] of pages) {
    const html = read(pagePath);
    const match = html.match(/<link rel="stylesheet" href="([^"]*eased-adaptation\.css[^"]*)">/);
    assert.ok(match, "Missing Eased adaptation stylesheet on " + pagePath);
    assert.equal(match[1].split("?")[0], expectedHref, "Incorrect stylesheet path on " + pagePath);
    const localPath = expectedHref.startsWith("/")
      ? resolve("website", expectedHref.slice(1))
      : resolve("website", dirname(pagePath), expectedHref);
    assert.ok(existsSync(localPath), "Stylesheet does not resolve for " + pagePath);
  }
});

test("Eased interaction layer defines motion, spacing, focus, concentric radii and reduced-motion behavior", () => {
  const css = read("eased-adaptation.css");
  for (const token of [
    "--eased-space-1", "--eased-space-2", "--eased-space-4", "--eased-space-8",
    "--eased-motion-enter", "--eased-motion-exit", "--eased-motion-press",
    "--eased-spring-snappy", "--eased-spring-enter", "--eased-radius-card",
    "--eased-radius-panel", "--eased-ring"
  ]) assert.ok(css.includes(token), "Missing design token " + token);
  assert.match(css, /@media \(hover:\s*hover\) and \(pointer:\s*fine\)/);
  assert.match(css, /:focus-visible/);
  assert.match(css, /:active/);
  assert.match(css, /prefers-reduced-motion:\s*reduce/);
  assert.match(css, /calc\(var\(--eased-parent-radius\)\s*-\s*var\(--eased-parent-inset\)\)/);
  assert.equal((css.match(/{/g) || []).length, (css.match(/}/g) || []).length, "Unbalanced CSS braces");
  assert.ok(!css.includes("color-mix("), "Avoid unsupported color-mix in the shared stylesheet");
});


test("shared legacy site motion foundation retains reduced-motion behavior", () => {
  const script = read("script.js");
  const styles = read("styles.css");
  assert.match(script, /reduceMotionQuery\.addEventListener\("change", syncMotionPreference\)/);
  assert.match(script, /motionToggle\.hidden = reduceMotionQuery\.matches/);
  const reducedMotionBlock = styles.slice(styles.lastIndexOf("@media (prefers-reduced-motion: reduce) {"));
  assert.ok(reducedMotionBlock.includes(".spotlight-surface::before"));
  assert.ok(reducedMotionBlock.includes(".tilt-phone .cinema-phone-bezel"));
});

test("standalone homepage preserves the uploaded heritage design and accessible motion controls", () => {
  const html = read("index.html");
  assert.ok(html.includes("<style>"), "The uploaded homepage must keep its embedded stylesheet");
  assert.ok(html.includes("--bg-primary: #101827"), "Deep navy must remain in the dark homepage palette");
  assert.ok(!html.includes("--bg-primary: #061A14"), "The old green dark palette must not return");
  assert.ok(html.includes("--accent: #D8AE56"), "Gold heritage accent must remain in the homepage");
  assert.ok(html.includes('id="noor-hero"'), "The uploaded hero section must remain present");
  assert.ok(html.includes('id="motion-toggle"'), "The manual motion control must remain present");
  assert.ok(html.includes("prefers-reduced-motion: reduce"), "Reduced-motion preferences must be respected");
  assert.ok(html.includes("function toggleMotion()"), "The uploaded motion toggle must remain functional");
  assert.ok(html.includes("function clearHeroSpotlight()"), "Hero spotlight cleanup must remain present");
});
