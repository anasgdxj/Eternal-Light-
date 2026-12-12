import test from "node:test";
import assert from "node:assert/strict";
import { existsSync, readFileSync } from "node:fs";
import vm from "node:vm";

const dataPath = new URL("../cards/cards-data.js", import.meta.url);
assert.ok(existsSync(dataPath), "cards-data.js must define the approved card catalog before publication");
const sandbox = { window: {} };
vm.runInNewContext(readFileSync(dataPath, "utf8"), sandbox, { filename: "cards-data.js" });
const catalog = sandbox.window.NoorShareCards;

const languages = ["ar", "tr", "en", "de", "fr", "id", "ur"];
const expected = {
  "dua-rabbana-201": {
    sourceUrl: "https://quran.com/ar/al-baqarah/201",
    referenceCode: "2:201",
    kind: "quran",
    arabicText: "رَبَّنَآ ءَاتِنَا فِي ٱلدُّنْيَا حَسَنَةٗ وَفِي ٱلْأٓخِرَةِ حَسَنَةٗ وَقِنَا عَذَابَ ٱلنَّارِ",
    excerpt: false
  },
  "dua-steadfast-hearts-3-8": {
    sourceUrl: "https://quran.com/3:8",
    referenceCode: "3:8",
    kind: "quran",
    arabicText: "رَبَّنَا لَا تُزِغْ قُلُوبَنَا بَعْدَ إِذْ هَدَيْتَنَا وَهَبْ لَنَا مِن لَّدُنكَ رَحْمَةً ۚ إِنَّكَ أَنتَ ٱلْوَهَّابُ",
    excerpt: false
  },
  "dua-prayer-and-family-14-40-41": {
    sourceUrl: "https://quran.com/ibrahim/40-41",
    referenceCode: "14:40–41",
    kind: "quran",
    arabicText: "رَبِّ ٱجْعَلْنِى مُقِيمَ ٱلصَّلَوٰةِ وَمِن ذُرِّيَّتِى ۚ رَبَّنَا وَتَقَبَّلْ دُعَآءِ\nرَبَّنَا ٱغْفِرْ لِى وَلِوَٰلِدَىَّ وَلِلْمُؤْمِنِينَ يَوْمَ يَقُومُ الْحِسَابُ",
    excerpt: false
  },
  "dua-for-believers-59-10": {
    sourceUrl: "https://quran.com/al-hashr/10",
    referenceCode: "59:10",
    kind: "quran",
    arabicText: "وَٱلَّذِينَ جَآءُو مِنۢ بَعْدِهِمْ يَقُولُونَ رَبَّنَا ٱغْفِرْ لَنَا وَلِإِخْوَٰنِنَا ٱلَّذِينَ سَبَقُونَا بِٱلْإِيمَٰنِ وَلَا تَجْعَلْ فِى قُلُوبِنَا غِلًّۭا لِّلَّذِينَ ءَامَنُواْ رَبَّنَآ إِنَّكَ رَءُوفٌۭ رَّحِيمٌ",
    excerpt: false
  },
  "dua-rabbana-286": {
    sourceUrl: "https://quran.com/ar/al-baqarah/286",
    referenceCode: "2:286",
    kind: "quran",
    arabicText: "رَبَّنَا لَا تُؤَاخِذْنَآ إِن نَّسِينَآ أَوْ أَخْطَأْنَا ۚ رَبَّنَا وَلَا تَحْمِلْ عَلَيْنَآ إِصْرٗا كَمَا حَمَلْتَهُۥ عَلَى ٱلَّذِينَ مِن قَبْلِنَا ۚ رَبَّنَا وَلَا تُحَمِّلْنَا مَا لَا طَاقَةَ لَنَا بِهِۦ ۖ وَٱعْفُ عَنَّا وَٱغْفِرْ لَنَا وَٱرْحَمْنَآ ۚ أَنتَ مَوْلَىٰنَا فَٱنصُرْنَا عَلَى ٱلْقَوْمِ ٱلْكَٰفِرِينَ",
    excerpt: true
  },
  "dhikr-la-hawla-bukhari-6384": {
    sourceUrl: "https://sunnah.com/bukhari:6384",
    referenceCode: "Sahih al-Bukhari 6384",
    kind: "hadith",
    arabicText: "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
    excerpt: false
  }
};

const requiredUiKeys = [
  "languageLabel", "backWebsite", "backCards", "directoryEyebrow", "directoryTitle",
  "directoryDescription", "quranLabel", "hadithLabel", "excerptLabel", "sourceLabel",
  "shareTitle", "shareDescription", "copyText", "copyLink", "copiedText", "copyFailed",
  "downloadImage", "browseCards", "cardCount", "relatedCards", "homeLink"
];

test("registers exactly the six approved cards with unique permanent slugs", () => {
  assert.ok(catalog, "window.NoorShareCards must be registered");
  assert.equal(catalog.cards.length, 6);
  const slugs = catalog.cards.map(card => card.slug);
  assert.equal(new Set(slugs).size, 6);
  assert.deepEqual([...slugs].sort(), Object.keys(expected).sort());
});

test("preserves every approved Arabic passage and exact source reference", () => {
  assert.ok(catalog, "window.NoorShareCards must be registered");
  for (const [slug, expectation] of Object.entries(expected)) {
    const card = catalog.cards.find(item => item.slug === slug);
    assert.ok(card, slug + " must exist");
    for (const [key, value] of Object.entries(expectation)) {
      assert.equal(card[key], value, slug + "." + key + " must match the verified source");
    }
    const source = new URL(card.sourceUrl);
    assert.ok(["quran.com", "sunnah.com"].includes(source.hostname), slug + " must use a primary source");
    assert.equal(card.downloadFileName, slug + ".png", slug + " must have a stable PNG download name");
  }
});

test("provides complete, non-empty localized UI and card metadata in all seven languages", () => {
  assert.ok(catalog, "window.NoorShareCards must be registered");
  assert.deepEqual([...catalog.languages].sort(), [...languages].sort());
  for (const language of languages) {
    const ui = catalog.ui[language];
    assert.ok(ui, "UI translations are required for " + language);
    for (const key of requiredUiKeys) {
      assert.equal(typeof ui[key], "string", language + "." + key + " must be a string");
      assert.ok(ui[key].trim().length > 0, language + "." + key + " must not be empty");
    }
    for (const card of catalog.cards) {
      assert.equal(typeof card.title[language], "string", card.slug + " title missing for " + language);
      assert.equal(typeof card.description[language], "string", card.slug + " description missing for " + language);
      assert.equal(typeof card.reference[language], "string", card.slug + " reference missing for " + language);
    }
  }
});

test("clearly marks Quran excerpts and does not label a hadith phrase as a full hadith", () => {
  assert.ok(catalog, "window.NoorShareCards must be registered");
  const excerpt = catalog.cards.find(card => card.slug === "dua-rabbana-286");
  const hadithDhikr = catalog.cards.find(card => card.kind === "hadith");
  assert.equal(excerpt.excerpt, true);
  assert.equal(hadithDhikr.referenceCode, "Sahih al-Bukhari 6384");
  assert.equal(hadithDhikr.kind, "hadith");
  assert.equal(hadithDhikr.arabicText, "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ");
});
