import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync, existsSync } from "node:fs";
import { resolve } from "node:path";

const root = resolve("website");
const read = (path) => readFileSync(resolve(root, path), "utf8");
const quranLines = read("tv/data/quran-uthmani.txt").split(/\r?\n/).filter((line) => line && !line.startsWith("#"));
const expected = {
  kursi: { surah: 2, ayahs: [255] },
  ikhlas: { surah: 112, ayahs: [1, 2, 3, 4] },
  falaq: { surah: 113, ayahs: [1, 2, 3, 4, 5] },
  nas: { surah: 114, ayahs: [1, 2, 3, 4, 5, 6] }
};

test("shareable Quran pages reproduce the bundled Tanzil Uthmani text exactly", () => {
  for (const [slug, spec] of Object.entries(expected)) {
    const page = read(`verses/${slug}/index.html`);
    const match = page.match(/<div class="verse-arabic" data-verse-text>([\s\S]*?)<\/div>/);
    assert.ok(match, `Missing Quran text container for ${slug}`);
    const source = spec.ayahs.map((ayah) => {
      const line = quranLines.find((entry) => {
        const fields = entry.split("|");
        return Number(fields[0]) === spec.surah && Number(fields[1]) === ayah;
      });
      assert.ok(line, `Missing Tanzil source record ${spec.surah}:${ayah}`);
      return line.split("|").slice(2).join("|");
    }).join("\n");
    assert.equal(match[1].trim(), source, `Quran text mismatch for ${slug}`);
    assert.ok(page.includes('href="/verses.css'), `Missing absolute stylesheet path for ${slug}`);
    assert.ok(page.includes('src="/verses.js'), `Missing absolute script path for ${slug}`);
    assert.ok(page.includes("https://tanzil.net"), `Missing Tanzil attribution for ${slug}`);
  }
});

test("verse directory, locale scripts, share controls and sitemap are complete", () => {
  const directory = read("verses/index.html");
  const localeScript = read("verses-locales.js");
  const runtime = read("verses.js");
  const sitemap = read("sitemap.xml");
  for (const language of ["ar", "tr", "en", "de", "fr", "id", "ur"]) {
    assert.match(localeScript, new RegExp(`\\n    ${language}:`), `Missing locale ${language}`);
    assert.ok(directory.includes(`hreflang="${language}"`), `Missing directory hreflang ${language}`);
  }
  for (const slug of Object.keys(expected)) {
    assert.ok(directory.includes(`./${slug}/`), `Missing directory link ${slug}`);
    assert.ok(sitemap.includes(`https://noor-alabad.pages.dev/verses/${slug}/`), `Missing sitemap URL ${slug}`);
  }
  for (const marker of ["data-share-panel", "data-share-whatsapp", "data-share-telegram", "data-share-copy"]) {
    assert.ok(directory.includes(marker), `Missing share control ${marker}`);
  }
  assert.ok(runtime.includes("navigator.clipboard.writeText"));
  assert.ok(existsSync(resolve(root, "verses.css")));
});

test("downloadable verse cards use the same Quran text and localized controls", () => {
  const runtime = read("verses.js");
  const locales = read("verses-locales.js");
  const directory = read("verses/index.html");
  assert.ok(directory.includes('data-verse-privacy'), "Directory privacy link must be localized");
  assert.ok(directory.includes('data-verse-i18n="languageLabel"'), "Directory language label must be localized");
  const requiredKeys = [
    "downloadCard", "downloadReady", "downloadError", "shareNative",
    "shareWhatsapp", "shareTelegram", "shareCopyLink", "privacy", "languageLabel"
  ];
  const languages = ["ar", "tr", "en", "de", "fr", "id", "ur"];
  for (let index = 0; index < languages.length; index += 1) {
    const language = languages[index];
    const start = locales.indexOf("    " + language + ":{");
    assert.notEqual(start, -1, "Missing locale block " + language);
    const nextLanguage = languages[index + 1];
    const end = nextLanguage ? locales.indexOf("\n    " + nextLanguage + ":{", start + 5) : locales.lastIndexOf("\n  };");
    const block = locales.slice(start, end === -1 ? locales.length : end);
    for (const key of requiredKeys) {
      assert.match(block, new RegExp("\\b" + key + ":"), "Missing " + key + " in " + language);
    }
  }
  for (const slug of Object.keys(expected)) {
    const page = read("verses/" + slug + "/index.html");
    assert.ok(page.includes("data-verse-download"), "Missing download-card action on " + slug);
    assert.ok(page.includes("data-verse-privacy"), "Missing localized privacy link on " + slug);
    const match = runtime.match(new RegExp(slug + ':"((?:[^"\\\\]|\\\\.)*)"'));
    assert.ok(match, "Missing runtime text for " + slug);
    const runtimeText = JSON.parse('"' + match[1] + '"');
    const sourceText = expected[slug].ayahs.map((ayah) => {
      const line = quranLines.find((entry) => {
        const fields = entry.split("|");
        return Number(fields[0]) === expected[slug].surah && Number(fields[1]) === ayah;
      });
      return line.split("|").slice(2).join("|");
    }).join("\n");
    assert.equal(runtimeText.replace(/\s+/g, " ").trim(), sourceText.replace(/\s+/g, " ").trim(), "Card text differs from Quran source for " + slug);
  }
  assert.ok(runtime.includes("canvas.toBlob"), "PNG export must use a real image blob");
  assert.ok(runtime.includes('window.dispatchEvent(new Event("noor:langchange"))'), "Share links must refresh after localized metadata updates");
  assert.ok(runtime.includes("window.NoorI18n?.getLang?.()"), "Verse pages must honor the site's detected language");
});
