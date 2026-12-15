import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import vm from "node:vm";

const read = (path) => readFileSync(new URL(path, import.meta.url), "utf8");
const html = read("../index.html");
const localeSource = read("../home-locale.js");
const runtime = read("../../website/i18n/runtime.js");
const css = read("../home-signature.css");

function createLocaleHarness(language) {
  const windowListeners = new Map();
  const document = {
    readyState: "loading",
    addEventListener() {},
    querySelectorAll() { return []; },
    documentElement: { dataset: {} }
  };
  const window = {
    NoorI18n: {
      getLang: () => language,
      getMeta: () => ({ intl: language }),
      boot() {}
    },
    addEventListener(name, callback) {
      windowListeners.set(name, callback);
    }
  };
  vm.runInNewContext(localeSource, { window, document, Intl, String, Number, Object });
  return window.NoorHomeLocale;
}

test("homepage inline JavaScript parses", () => {
  const inlineScripts = [...html.matchAll(/<script\b(?![^>]*\bsrc=)[^>]*>([\s\S]*?)<\/script>/gi)]
    .map((match) => match[1])
    .filter((source) => source.trim());
  assert.ok(inlineScripts.length > 0, "homepage inline application script exists");
  for (const [index, source] of inlineScripts.entries()) {
    assert.doesNotThrow(() => new vm.Script(source), `inline script ${index + 1}`);
  }
  assert.doesNotThrow(() => new vm.Script(localeSource));
});

test("homepage uses only the approved Arabic and English runtime", () => {
  assert.match(runtime, /const LANG_ORDER = \["ar", "en"\];/);
  assert.match(html, /hreflang="ar"/);
  assert.match(html, /hreflang="en"/);
  assert.match(html, /data-lang-switcher/);
  assert.match(html, /home-locale\.js/);
});

test("Arabic is the default unless a saved or URL language choice exists", () => {
  assert.match(runtime, /const DEFAULT_LANG = "ar";/);
  assert.match(runtime, /function detectInitialLang\(\)\s*\{\s*return readUrlLang\(\)\s*\|\|\s*readStoredLang\(\)\s*\|\|\s*DEFAULT_LANG;\s*\}/);
});

test("every visible homepage translation marker has Arabic and English copy", () => {
  const keys = new Set();
  for (const match of html.matchAll(/data-home-i18n(?:-html)?="([^"]+)"/g)) {
    keys.add(match[1].trim());
  }
  for (const match of html.matchAll(/data-home-i18n-attr="([^"]+)"/g)) {
    for (const pair of match[1].split(";")) {
      const separator = pair.indexOf(":");
      if (separator >= 0) keys.add(pair.slice(separator + 1).trim());
    }
  }
  const requiredDynamic = [
    "status.live", "status.unavailable", "status.reviewLoadError",
    "status.reviewTooShort", "status.submitting", "status.reviewReceived",
    "status.reviewFailed", "status.copied", "status.copyFailed",
    "status.downloadStarted", "status.tvOpened", "status.noReviews",
    "status.copiedAyah", "status.tasbihComplete", "status.visitor",
    "sections.nextPrayer", "status.loadingPrayer", "status.source",
    "status.cityUpdated", "status.prayerFallback",
    "prayers.fajr", "prayers.sunrise", "prayers.dhuhr", "prayers.asr",
    "prayers.maghrib", "prayers.isha",
    "ayahs.surah1", "ayahs.tafsir1", "ayahs.surah2", "ayahs.tafsir2",
    "ayahs.surah3", "ayahs.tafsir3",
    "tvCards.quran", "tvCards.quranDesc", "tvCards.quranBadge",
    "tvCards.juz", "tvCards.juzDesc", "tvCards.juzBadge",
    "tvCards.recitations", "tvCards.recitationsDesc", "tvCards.recitationsBadge",
    "tvCards.adhkar", "tvCards.adhkarDesc", "tvCards.adhkarBadge"
  ];
  for (const key of requiredDynamic) keys.add(key);

  for (const language of ["ar", "en"]) {
    const dictionary = createLocaleHarness(language);
    for (const key of keys) {
      const value = dictionary.get(key, "__MISSING_TRANSLATION__");
      assert.notEqual(value, "__MISSING_TRANSLATION__", `${language} translation missing: ${key}`);
      assert.ok(typeof value === "string" && value.length > 0, `${language} translation is empty: ${key}`);
    }
  }
});

test("the homepage keeps critical interactive feature hooks intact", () => {
  const requiredIds = [
    "noor-hero", "phone-stage-wrapper", "tilt-phone-card",
    "phone-screen-body", "bento-tools", "tasbih-tap-button",
    "tasbih-number-display", "prayer-city-select", "prayer-times-grid",
    "daily-ayah-body", "tv-cards-container", "tv-live-preview-banner",
    "community-review-form", "rating-average", "rating-count",
    "download-count", "feedback-items-container", "download-modal",
    "privacy-modal", "toast-notification"
  ];
  const ids = [...html.matchAll(/\bid=["']([^"']+)["']/g)].map((match) => match[1]);
  const duplicates = ids.filter((id, index) => ids.indexOf(id) !== index);
  assert.deepEqual([...new Set(duplicates)], [], "homepage IDs must remain unique");
  for (const id of requiredIds) assert.ok(ids.includes(id), `missing existing interaction id: ${id}`);

  assert.match(html, /\/api\/site-stats/);
  assert.match(html, /\/api\/reviews/);
  assert.match(html, /\/downloads\/app-release\.apk/);
  assert.match(html, /#tv-showcase/);
  assert.match(html, /#community-section/);
});

test("the signature system is the bespoke navy, ivory and antique-gold palette", () => {
  assert.match(css, /--bg-primary:\s*#08142B/i);
  assert.match(css, /--bg-primary:\s*#F3EEE3/i);
  assert.match(css, /--accent:\s*#D8B879/i);
  assert.doesNotMatch(css, /--green|emerald/i);
  assert.match(css, /hero-constellation/);
  assert.match(css, /prefers-reduced-motion/);
  assert.match(css, /max-width:\s*600px/);
  assert.match(html, /class="hero-constellation"/);
  assert.ok(html.indexOf("home-signature.css") > html.indexOf("</style>"),
    "signature styles must load after the legacy inline styles");
});
