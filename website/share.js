(() => {
  "use strict";
  const panels = document.querySelectorAll("[data-share-panel]");
  if (!panels.length) return;

  const canonical = document.querySelector('link[rel="canonical"]')?.href || window.location.href.split("#")[0];
  const pageTitle = document.querySelector('meta[property="og:title"]')?.content || document.title;
  const pageDescription = document.querySelector('meta[property="og:description"]')?.content
    || document.querySelector('meta[name="description"]')?.content
    || "أدوات مجانية من نُور الأَبَد.";
  const shareText = "أشاركك " + pageTitle + " — " + pageDescription + " من نُور الأَبَد، مجاناً ودون إعلانات.";

  const makeUrl = (source) => {
    const url = new URL(canonical, window.location.origin);
    url.hash = "";
    url.searchParams.set("utm_source", source);
    url.searchParams.set("utm_medium", "organic_share");
    url.searchParams.set("utm_campaign", "noor_growth");
    return url.toString();
  };

  const setStatus = (panel, message, error = false) => {
    const output = panel.querySelector("[data-share-status]");
    if (!output) return;
    output.textContent = message;
    output.dataset.state = error ? "error" : "success";
  };

  panels.forEach((panel) => {
    const whatsapp = panel.querySelector("[data-share-whatsapp]");
    const telegram = panel.querySelector("[data-share-telegram]");
    const nativeButton = panel.querySelector("[data-share-native]");
    const copyButton = panel.querySelector("[data-share-copy]");

    if (whatsapp) {
      whatsapp.href = "https://wa.me/?text=" + encodeURIComponent(shareText + " " + makeUrl("whatsapp"));
      whatsapp.target = "_blank";
      whatsapp.rel = "noopener noreferrer";
    }
    if (telegram) {
      telegram.href = "https://t.me/share/url?" + new URLSearchParams({
        url: makeUrl("telegram"),
        text: shareText
      }).toString();
      telegram.target = "_blank";
      telegram.rel = "noopener noreferrer";
    }

    nativeButton?.addEventListener("click", async () => {
      if (!navigator.share) {
        setStatus(panel, t("share.unavailable", "Direct sharing is not supported in this browser. Use WhatsApp, Telegram, or copy the link."));
        return;
      }
      try {
        await navigator.share({ title: pageTitle, text: shareText, url: makeUrl("native_share") });
        setStatus(panel, t("share.opened", "Your device share sheet was opened."));
      } catch (error) {
        if (error?.name !== "AbortError") setStatus(panel, t("share.error", "Sharing failed on this device. Use another share link or copy the URL."), true);
      }
    });

    copyButton?.addEventListener("click", async () => {
      const value = makeUrl("copy_link");
      try {
        if (navigator.clipboard?.writeText) {
          await navigator.clipboard.writeText(value);
        } else {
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
        }
        setStatus(panel, t("share.copied", "Link copied. Send it to someone who may find it useful."));
      } catch (_) {
        setStatus(panel, t("share.copyFailed", "Automatic copy failed. Copy the page URL from your browser bar."), true);
      }
    });
  });
})();