import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const script = readFileSync(new URL("../script.js", import.meta.url), "utf8");
const start = script.indexOf("Hero spotlight: keep only the newest pointer sample");
const end = script.indexOf("let activeSpotSurface = null;", start);
const spotlight = script.slice(start, end);

test("hero spotlight keeps the latest pointer sample and batches work per frame", () => {
  assert.notEqual(start, -1, "Hero spotlight block must exist");
  assert.match(spotlight, /latestHeroPointer = \{ clientX: event\.clientX, clientY: event\.clientY \}/);
  assert.match(spotlight, /if \(heroSpotlightFrame\) return/);
  assert.match(spotlight, /requestAnimationFrame\(/);
  assert.match(spotlight, /getBoundingClientRect\(\)/);
  assert.match(spotlight, /if \(!rect\.width \|\| !rect\.height\)/);
});

test("hero spotlight cancels stale work on leave, reduced motion, and manual pause", () => {
  assert.match(spotlight, /cancelAnimationFrame\(heroSpotlightFrame\)/);
  assert.match(spotlight, /pointerleave/);
  assert.match(spotlight, /reduceMotionQuery\.addEventListener\("change"/);
  assert.match(script, /if \(paused\) clearHeroSpotlight\(\)/);
});
