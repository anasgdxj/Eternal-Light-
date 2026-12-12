import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const script = readFileSync(new URL("../script.js", import.meta.url), "utf8");
const start = script.indexOf("One hero-only cursor spotlight");
const end = script.indexOf("Header depth follows", start);
const spotlight = script.slice(start, end);

test("hero spotlight coalesces pointer samples to the latest frame", () => {
  assert.notEqual(start, -1, "Hero spotlight block must exist");
  assert.match(spotlight, /latestPointer = \{ clientX: event\.clientX, clientY: event\.clientY \}/);
  assert.match(spotlight, /if \(spotlightFrame\) return/);
  assert.match(spotlight, /requestAnimationFrame\(/);
  assert.match(spotlight, /getBoundingClientRect\(\)/);
});

test("hero spotlight cancels pending work when leaving or enabling reduced motion", () => {
  assert.match(spotlight, /cancelAnimationFrame\(spotlightFrame\)/);
  assert.match(spotlight, /pointerleave/);
  assert.match(spotlight, /prefers-reduced-motion: reduce/);
  assert.match(spotlight, /motionPreference\.addEventListener\("change"/);
  assert.match(spotlight, /if \(!rect\.width \|\| !rect\.height\) return/);
});
