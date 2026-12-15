import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const html = readFileSync("website/index.html", "utf8");
const inlineScripts = [...html.matchAll(/<script\b(?![^>]*\bsrc=)[^>]*>([\s\S]*?)<\/script>/gi)]
  .map((match) => match[1])
  .filter((source) => source.trim());
const script = inlineScripts.at(-1) || "";
const start = script.indexOf("Hero cursor spotlight: keep the newest pointer sample");
const end = script.indexOf("const motionPreference", start);
const spotlight = start >= 0 && end > start ? script.slice(start, end) : "";

test("hero spotlight keeps the latest pointer sample and batches work per frame", () => {
  assert.notEqual(start, -1, "Hero spotlight block must exist in the homepage script");
  assert.match(spotlight, /latestHeroPointer = \{ clientX: event\.clientX, clientY: event\.clientY \}/);
  assert.match(spotlight, /if \(heroSpotlightFrame\) return/);
  assert.match(spotlight, /requestAnimationFrame\(/);
  assert.match(spotlight, /getBoundingClientRect\(\)/);
  assert.match(spotlight, /if \(!rect\.width \|\| !rect\.height\)/);
});

test("hero spotlight cancels stale work on leave and reduced-motion preference", () => {
  assert.match(spotlight, /cancelAnimationFrame\(heroSpotlightFrame\)/);
  assert.match(spotlight, /pointerleave/);
  assert.match(script, /motionPreference\.addEventListener\('change'/);
  assert.match(script, /if \(motionPaused\) \{\s*clearHeroSpotlight\(\);/);
});
