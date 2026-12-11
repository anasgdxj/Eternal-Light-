(() => {
  "use strict";

  const catalog = window.NoorShareCards;
  if (!catalog || !Array.isArray(catalog.cards)) {
    console.error("Noor share cards catalog is unavailable.");
    return;
  }

  const root = document.documentElement;
  const body = document.body;
  const slug = body.dataset.cardSlug || "";
  const isDirectory = body.hasAttribute("data-cards-directory");
  const card = catalog.cards.find(item => item.slug === slug) || null;
  const fallbackLanguage = "en";

  const getLanguage = () => {
    const current = window.NoorI18n?.getLang?.() || root.lang || fallbackLanguage;
    return catalog.languages.includes(current) ? current : fallbackLanguage;
  };

  const t = (key, fallback = "") => {
    const language = getLanguage();
    return catalog.ui[language]?.[key] || catalog.ui[fallbackLanguage]?.[key] || fallback;
  };

  const localized = (map, fallback = "") => {
    const language = getLanguage();
    return map?.[language] || map?.[fallbackLanguage] || fallback;
  };

  const setMeta = (selector, value) => {
    if (typeof value !== "string" || !value) return;
    const element = document.head.querySelector(selector);
    if (element) element.setAttribute("content", value);
  };

  const updateCardMetadata = () => {
    const language = getLanguage();
    const title = isDirectory
      ? t("directoryTitle")
      : localized(card?.title, "نُور الأَبَد");
    const description = isDirectory
      ? t("directoryDescription")
      : localized(card?.description, "");

    if (title) document.title = title + " — نُور الأَبَد";
    setMeta('meta[name="description"]', description);
    setMeta('meta[property="og:title"]', title + " — نُور الأَبَد");
    setMeta('meta[property="og:description"]', description);
    setMeta('meta[name="twitter:title"]', title + " — نُور الأَبَد");
    setMeta('meta[name="twitter:description"]', description);
    setMeta('meta[property="og:locale"]', window.NoorI18n?.getMeta?.(language)?.ogLocale || language);

    const canonical = document.head.querySelector('link[rel="canonical"]');
    if (canonical) {
      const baseUrl = new URL(canonical.href, window.location.origin);
      baseUrl.search = "";
      baseUrl.hash = "";
      const hasLanguageParameter = new URLSearchParams(window.location.search).has("lang");
      const canonicalUrl = language === "ar" && !hasLanguageParameter
        ? baseUrl.toString()
        : baseUrl.toString() + "?lang=" + encodeURIComponent(language);
      canonical.setAttribute("href", canonicalUrl);
      setMeta('meta[property="og:url"]', canonicalUrl);
    }

    const jsonLd = document.head.querySelector('script[type="application/ld+json"]');
    if (jsonLd?.textContent) {
      try {
        const structured = JSON.parse(jsonLd.textContent);
        structured.name = title;
        structured.description = description;
        structured.inLanguage = language;
        if (card?.sourceUrl) structured.citation = card.sourceUrl;
        jsonLd.textContent = JSON.stringify(structured);
      } catch (_) {}
    }
  };

  const applyLocale = () => {
    const language = getLanguage();
    const ui = catalog.ui[language] || catalog.ui[fallbackLanguage];

    document.querySelectorAll("[data-cards-ui]").forEach(element => {
      const key = element.getAttribute("data-cards-ui");
      if (typeof ui[key] === "string") element.textContent = ui[key];
    });

    const selector = document.querySelector("[data-card-language]");
    if (selector) {
      selector.value = language;
      selector.setAttribute("aria-label", ui.languageLabel);
    }

    if (card) {
      const title = localized(card.title);
      const description = localized(card.description);
      const reference = localized(card.reference);
      const titleNode = document.querySelector("[data-card-title]");
      const descriptionNode = document.querySelector("[data-card-description]");
      const referenceNode = document.querySelector("[data-card-reference]");
      const kindNode = document.querySelector("[data-card-kind]");
      const sourceLink = document.querySelector("[data-card-source-link]");
      const download = document.querySelector("[data-card-download]");
      const copyButton = document.querySelector("[data-card-copy-text]");

      if (titleNode) titleNode.textContent = title;
      if (descriptionNode) descriptionNode.textContent = description;
      if (referenceNode) referenceNode.textContent = reference;
      if (kindNode) kindNode.textContent = card.kind === "hadith" ? ui.hadithLabel : ui.quranLabel;
      if (sourceLink) {
        sourceLink.href = card.sourceUrl;
        sourceLink.textContent = ui.openSource;
        sourceLink.rel = "noopener noreferrer";
        sourceLink.target = "_blank";
      }
      if (download) {
        download.setAttribute("aria-label", ui.downloadImage + ": " + title);
      }
      if (copyButton) {
        copyButton.setAttribute("aria-label", ui.copyText + ": " + title);
      }

      document.querySelectorAll("[data-card-excerpt]").forEach(element => {
        element.hidden = !card.excerpt;
        element.textContent = card.excerpt ? ui.excerptLabel : "";
      });

      const quote = document.querySelector("[data-card-quote]");
      if (quote) {
        quote.lang = "ar";
        quote.dir = "rtl";
      }
    }

    document.querySelectorAll("[data-card-tile]").forEach(tile => {
      const item = catalog.cards.find(entry => entry.slug === tile.dataset.cardTile);
      if (!item) return;
      const titleNode = tile.querySelector("[data-card-tile-title]");
      const descriptionNode = tile.querySelector("[data-card-tile-description]");
      const referenceNode = tile.querySelector("[data-card-tile-reference]");
      const kindNode = tile.querySelector("[data-card-tile-kind]");
      const image = tile.querySelector("[data-card-tile-image]");
      if (titleNode) titleNode.textContent = localized(item.title);
      if (descriptionNode) descriptionNode.textContent = localized(item.description);
      if (referenceNode) referenceNode.textContent = localized(item.reference);
      if (kindNode) kindNode.textContent = item.kind === "hadith" ? ui.hadithLabel : ui.quranLabel;
      if (image) {
        image.alt = localized(item.title);
        image.src = "/assets/screens/home-dark.jpg";
      }
    });

    updateCardMetadata();
  };

  const copyText = async value => {
    if (navigator.clipboard?.writeText) {
      await navigator.clipboard.writeText(value);
      return;
    }

    const field = document.createElement("textarea");
    field.value = value;
    field.setAttribute("readonly", "");
    field.style.position = "fixed";
    field.style.opacity = "0";
    document.body.append(field);
    field.select();
    const copied = document.execCommand("copy");
    field.remove();
    if (!copied) throw new Error("clipboard_unavailable");
  };

  const copyCardText = async () => {
    if (!card) return;
    const language = getLanguage();
    const ui = catalog.ui[language] || catalog.ui[fallbackLanguage];
    const canonical = document.querySelector('link[rel="canonical"]')?.href || window.location.href.split("#")[0];
    const payload = [
      card.arabicText,
      localized(card.reference),
      card.sourceUrl,
      canonical,
      "نُور الأَبَد — noor-alabad.pages.dev"
    ].join("\n\n");
    const status = document.querySelector("[data-card-status]");

    try {
      await copyText(payload);
      if (status) status.textContent = ui.copiedText;
    } catch (_) {
      if (status) status.textContent = ui.copyFailed;
    }
  };

  const wrapArabicText = (context, text, maxWidth) => {
    const paragraphs = String(text || "").split("\n");
    const output = [];
    for (const paragraph of paragraphs) {
      const words = paragraph.split(/\s+/).filter(Boolean);
      let line = "";
      for (const word of words) {
        const candidate = line ? line + " " + word : word;
        if (line && context.measureText(candidate).width > maxWidth) {
          output.push(line);
          line = word;
        } else {
          line = candidate;
        }
      }
      if (line) output.push(line);
    }
    return output;
  };

  const canvasBlob = canvas => new Promise((resolve, reject) => {
    canvas.toBlob(blob => {
      if (blob) resolve(blob);
      else reject(new Error("png_export_failed"));
    }, "image/png");
  });

  const createCardPng = async () => {
    if (!card) throw new Error("card_not_found");
    if (!("HTMLCanvasElement" in window)) throw new Error("canvas_unavailable");

    if (document.fonts?.ready) await document.fonts.ready;

    const canvas = document.createElement("canvas");
    canvas.width = 1200;
    canvas.height = 630;
    const context = canvas.getContext("2d");
    if (!context) throw new Error("canvas_context_unavailable");

    const language = getLanguage();
    const ui = catalog.ui[language] || catalog.ui[fallbackLanguage];
    const title = localized(card.title);
    const reference = localized(card.reference);
    const kind = card.kind === "hadith" ? ui.hadithLabel : ui.quranLabel;
    const gold = "#d8ae56";
    const ink = "#f7f3e8";
    const muted = "#b9c8bf";

    const background = context.createLinearGradient(0, 0, 1200, 630);
    background.addColorStop(0, "#0b261c");
    background.addColorStop(0.55, "#03130e");
    background.addColorStop(1, "#102a20");
    context.fillStyle = background;
    context.fillRect(0, 0, 1200, 630);

    context.strokeStyle = "rgba(216,174,86,0.72)";
    context.lineWidth = 3;
    context.strokeRect(26, 26, 1148, 578);
    context.strokeStyle = "rgba(216,174,86,0.22)";
    context.lineWidth = 1;
    context.strokeRect(40, 40, 1120, 550);

    context.fillStyle = "rgba(216,174,86,0.055)";
    for (let i = 0; i < 6; i += 1) {
      context.beginPath();
      context.arc(i % 2 ? 1100 : 100, 125 + i * 76, 58 + i * 5, 0, Math.PI * 2);
      context.fill();
    }

    context.textAlign = "center";
    context.direction = "rtl";
    context.fillStyle = gold;
    context.font = '700 34px "Amiri", serif';
    context.fillText("نُور الأَبَد", 600, 94);

    context.fillStyle = muted;
    context.font = '600 22px "Cairo", sans-serif';
    context.fillText(kind, 600, 139);

    context.fillStyle = ink;
    context.font = '700 30px "Cairo", sans-serif';
    context.fillText(title, 600, 190, 1000);

    let fontSize = 43;
    let lines = [];
    let lineHeight = 66;
    while (fontSize >= 32) {
      context.font = fontSize + 'px "Amiri", serif';
      lines = wrapArabicText(context, card.arabicText, 1010);
      lineHeight = Math.round(fontSize * 1.58);
      if (lines.length * lineHeight <= 286) break;
      fontSize -= 2;
    }

    context.font = fontSize + 'px "Amiri", serif';
    context.fillStyle = ink;
    context.direction = "rtl";
    context.textAlign = "center";
    const quoteHeight = lines.length * lineHeight;
    let y = 345 - quoteHeight / 2 + fontSize;
    lines.forEach(line => {
      context.fillText(line, 600, y, 1030);
      y += lineHeight;
    });

    context.strokeStyle = "rgba(216,174,86,0.42)";
    context.beginPath();
    context.moveTo(235, 510);
    context.lineTo(965, 510);
    context.stroke();

    context.fillStyle = gold;
    context.font = '600 20px "Cairo", sans-serif';
    context.fillText(reference, 600, 548, 990);

    context.fillStyle = muted;
    context.font = '500 18px "Cairo", sans-serif';
    context.fillText("noor-alabad.pages.dev", 600, 581);
    context.textAlign = "start";
    context.direction = "ltr";

    return canvasBlob(canvas);
  };

  const downloadCardImage = async () => {
    if (!card) return;
    const button = document.querySelector("[data-card-download]");
    const status = document.querySelector("[data-card-status]");
    const originalText = button?.textContent || "";
    if (button) button.disabled = true;

    try {
      const blob = await createCardPng();
      const objectUrl = URL.createObjectURL(blob);
      const anchor = document.createElement("a");
      anchor.href = objectUrl;
      anchor.download = card.downloadFileName;
      anchor.style.display = "none";
      document.body.append(anchor);
      anchor.click();
      anchor.remove();
      window.setTimeout(() => URL.revokeObjectURL(objectUrl), 1500);
      if (status) status.textContent = t("downloadImage") + " ✓";
    } catch (error) {
      if (status) status.textContent = t("copyFailed");
      console.error("Noor card PNG export failed.", error);
    } finally {
      if (button) {
        button.disabled = false;
        button.textContent = originalText || t("downloadImage");
      }
    }
  };

  const languageSelector = document.querySelector("[data-card-language]");
  if (languageSelector) {
    languageSelector.addEventListener("change", () => {
      const next = languageSelector.value;
      if (window.NoorI18n?.setLanguage) {
        window.NoorI18n.setLanguage(next, { persist: true, updateUrl: true });
      }
    });
  }

  document.querySelector("[data-card-copy-text]")?.addEventListener("click", copyCardText);
  document.querySelector("[data-card-download]")?.addEventListener("click", downloadCardImage);

  window.addEventListener("noor:langchange", applyLocale);
  applyLocale();

  window.NoorCardsRuntime = Object.freeze({
    getCard: () => card,
    getLanguage,
    applyLocale,
    createCardPng
  });
})();