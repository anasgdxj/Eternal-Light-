import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const css = readFileSync(new URL("../styles.css", import.meta.url), "utf8");

test("the final mobile hero override follows the editorial desktop rules", () => {
  const editorial = css.lastIndexOf("NOOR — EDITORIAL PRODUCT DESIGN");
  const repair = css.lastIndexOf("MOBILE HERO FLOW REPAIR");
  assert.ok(editorial >= 0, "The editorial design layer must exist");
  assert.ok(repair > editorial, "The mobile repair must come after the desktop design layer");
  const mobileRules = css.slice(repair);
  assert.match(mobileRules, /@media\s*\(max-width:\s*900px\)/);
  assert.match(mobileRules, /\.keynote-hero\s*\{[^}]*min-height:\s*0;/s);
  assert.match(mobileRules, /\.keynote-hero-inner\s*\{[^}]*grid-template-columns:\s*minmax\(0,\s*1fr\)/s);
  assert.match(mobileRules, /\.keynote-hero-device\s+\.cinema-phone-bezel\s*\{[^}]*width:\s*min\(48vw,\s*220px\)/s);
});

test("the mobile download dock retains safe-area clearance below page content", () => {
  assert.match(css, /body\s*\{[^}]*padding-bottom:\s*calc\(86px\s*\+\s*env\(safe-area-inset-bottom\)\)/s);
  assert.match(css, /\.mobile-download-dock\s*\{[^}]*position:\s*fixed/);
});
