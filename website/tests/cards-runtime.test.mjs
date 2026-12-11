import test from "node:test";
import assert from "node:assert/strict";
import { existsSync, readFileSync } from "node:fs";

const runtimePath = new URL("../cards/cards.js", import.meta.url);
assert.ok(existsSync(runtimePath), "cards.js must exist before the card UI can be used");
const source = readFileSync(runtimePath, "utf8");

test("card runtime reuses NoorI18n and applies locale changes without a reload", () => {
  assert.match(source, /NoorI18n\?\.getLang\?\./);
  assert.match(source, /NoorI18n\?\.setLanguage/);
  assert.match(source, /noor:langchange/);
  assert.match(source, /data-card-language/);
});

test("copy text includes the original Arabic passage, reference, canonical URL and site brand", () => {
  assert.match(source, /arabicText/);
  assert.match(source, /reference/);
  assert.match(source, /canonical/);
  assert.match(source, /noor-alabad\.pages\.dev/);
  assert.match(source, /data-card-copy-text/);
  assert.match(source, /navigator\.clipboard/);
});

test("PNG export uses RTL canvas text, waits for fonts and writes a real PNG blob", () => {
  assert.match(source, /document\.fonts\?\.ready/);
  assert.match(source, /context\.direction\s*=\s*["']rtl["']/);
  assert.match(source, /canvas\.toBlob/);
  assert.match(source, /image\/png/);
  assert.match(source, /data-card-download/);
  assert.match(source, /downloadFileName/);
});

test("card metadata is localized while Arabic Quran and hadith text is preserved", () => {
  assert.match(source, /og:title/);
  assert.match(source, /og:description/);
  assert.match(source, /twitter:title/);
  assert.match(source, /card\.arabicText/);
  assert.doesNotMatch(source, /innerHTML\s*=\s*card\.arabicText/);
});
