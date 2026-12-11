import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import vm from "node:vm";

const source = readFileSync(new URL("../tools-locales.js", import.meta.url), "utf8");
const sandbox = { window: {} };
vm.runInNewContext(source, sandbox, { filename: "tools-locales.js" });
const locales = sandbox.window.NoorToolLocales;

const supported = ["ar", "tr", "en", "de", "fr", "id", "ur"];
const requiredKeys = [
  "common.languageLabel", "common.toolsNav", "common.toolsFooter", "common.brand", "common.backSite", "common.backTools", "common.privacy",
  "share.messagePrefix", "share.eyebrow", "share.optionsLabel", "share.title", "share.description", "share.native", "share.whatsapp", "share.telegram",
  "share.copy", "share.unavailable", "share.opened", "share.copied", "share.copyFailed",
  "home.toolsEyebrow", "home.toolsTitle", "home.toolsDescription",
  "home.prayerTitle", "home.prayerDescription", "home.qiblaTitle", "home.qiblaDescription",
  "home.tasbihTitle", "home.tasbihDescription", "home.allTools",
  "directory.eyebrow", "directory.gridLabel", "directory.title", "directory.description", "directory.prayerTitle",
  "directory.prayerDescription", "directory.prayerAction", "directory.qiblaTitle",
  "directory.qiblaDescription", "directory.qiblaAction", "directory.tasbihTitle",
  "directory.tasbihDescription", "directory.tasbihAction",
  "prayer.eyebrow", "prayer.title", "prayer.intro", "prayer.city", "prayer.country",
  "prayer.method", "prayer.methodDiyanet", "prayer.methodUmmAlQura",
  "prayer.methodMuslimWorldLeague", "prayer.methodISNA", "prayer.submit",
  "prayer.initialStatus", "prayer.loading", "prayer.cityRequired", "prayer.networkError", "prayer.genericError",
  "prayer.invalidResponse", "prayer.noCity", "prayer.resultTitle", "prayer.sourceNote",
  "prayer.fajr", "prayer.sunrise", "prayer.dhuhr", "prayer.asr", "prayer.maghrib", "prayer.isha",
  "qibla.eyebrow", "qibla.compassLabel", "qibla.title", "qibla.intro", "qibla.button", "qibla.permissionStatus",
  "qibla.unsupported", "qibla.waiting", "qibla.success", "qibla.permissionDenied",
  "qibla.positionUnavailable", "qibla.timeout", "qibla.genericError", "qibla.footnote",
  "tasbih.eyebrow", "tasbih.title", "tasbih.intro", "tasbih.dhikrLabel", "tasbih.increment",
  "tasbih.reset", "tasbih.saved", "tasbih.resetDone", "tasbih.footnote",
  "meta.homeTitle", "meta.homeDescription", "meta.directoryTitle", "meta.directoryDescription",
  "meta.prayerTitle", "meta.prayerDescription", "meta.qiblaTitle", "meta.qiblaDescription",
  "meta.tasbihTitle", "meta.tasbihDescription", "privacy.websiteAnalyticsDisclosure"
];

function readPath(value, path) {
  return path.split(".").reduce((current, part) => current?.[part], value);
}

test("provides all seven website languages with correct writing direction", () => {
  assert.ok(locales, "tools-locales.js must register window.NoorToolLocales");
  assert.deepEqual(Object.keys(locales).sort(), [...supported].sort());
  assert.equal(locales.ar.dir, "rtl");
  assert.equal(locales.ur.dir, "rtl");
  for (const code of ["tr", "en", "de", "fr", "id"]) {
    assert.equal(locales[code].dir, "ltr", code + " must be left-to-right");
  }
});

test("every language provides every tool, share, SEO, and privacy translation", () => {
  assert.ok(locales, "tools-locales.js must register window.NoorToolLocales");
  for (const code of supported) {
    for (const key of requiredKeys) {
      const value = readPath(locales[code], key);
      assert.equal(typeof value, "string", code + "." + key + " must be a string");
      assert.ok(value.trim().length > 0, code + "." + key + " must not be empty");
    }
  }
});

test("locale data exports consistent page metadata and prayer-method choices", () => {
  assert.ok(locales, "tools-locales.js must register window.NoorToolLocales");
  for (const code of supported) {
    assert.equal(locales[code].meta.languages.length, 7, code + " must list all language options");
    assert.equal(locales[code].prayer.methods.length, 4, code + " must retain all calculation methods");
  }
});
