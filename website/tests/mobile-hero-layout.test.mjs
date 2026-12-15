import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const signature = readFileSync("website/home-signature.css", "utf8");
const base = readFileSync("website/styles.css", "utf8");

test("the celestial desktop hero has a single-column repair for tablet and mobile", () => {
  const desktop = signature.indexOf(".noor-hero-section {");
  const tablet = signature.indexOf("@media (max-width: 820px)");
  const mobile = signature.indexOf("@media (max-width: 600px)");
  assert.ok(desktop >= 0, "The bespoke homepage hero design must exist");
  assert.ok(tablet > desktop, "Tablet overrides must follow the desktop hero rules");
  assert.ok(mobile > tablet, "Mobile overrides must follow tablet rules");
  const tabletRules = signature.slice(tablet, mobile);
  const mobileRules = signature.slice(mobile);
  assert.match(tabletRules, /grid-template-columns: minmax\(0, 1fr\) !important/);
  assert.match(tabletRules, /#phone-stage-wrapper \{[^}]*width: 100%/s);
  assert.match(mobileRules, /#tilt-phone-card \{[^}]*max-width: min\(100%, 330px\)/s);
  assert.match(mobileRules, /\.home-language-switcher/);
  assert.match(signature, /prefers-reduced-motion/);
});

test("the existing mobile download dock retains safe-area clearance below page content", () => {
  assert.match(base, /body\s*\{[^}]*padding-bottom:\s*calc\(86px\s*\+\s*env\(safe-area-inset-bottom\)\)/s);
  assert.match(base, /\.mobile-download-dock\s*\{[^}]*position:\s*fixed/);
});
