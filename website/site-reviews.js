const API_BASE = "";
const PENDING_STORAGE_KEY = "noor-pending-review-v1";
const INITIAL_VISIBLE = 4;

const $ = (selector, root = document) => root.querySelector(selector);
const $$ = (selector, root = document) => Array.from(root.querySelectorAll(selector));

function tr(key, fallback, params) {
  const api = window.NoorI18n;
  const value = api && typeof api.t === "function" ? api.t(key, params) : undefined;
  return typeof value === "string" && value ? value : fallback;
}

function getRatingLabels() {
  const api = window.NoorI18n;
  const labels = api && typeof api.t === "function" ? api.t("home.form.ratingLabels") : null;
  if (labels && typeof labels === "object") return labels;
  return {
    1: "يحتاج تحسين",
    2: "مقبول",
    3: "تجربة جيدة",
    4: "جيد جداً",
    5: "تجربة رائعة"
  };
}

const formatNumber = value => {
  if (window.NoorI18n && typeof window.NoorI18n.formatNumber === "function") {
    return window.NoorI18n.formatNumber(value);
  }
  return new Intl.NumberFormat(document.documentElement.lang || "ar").format(Number(value) || 0);
};

function formatDateLocalized(iso) {
  if (!iso) return "";
  if (window.NoorI18n && typeof window.NoorI18n.formatDate === "function") {
    return window.NoorI18n.formatDate(iso);
  }
  const parsed = new Date(iso);
  if (Number.isNaN(parsed.getTime())) return "";
  return new Intl.DateTimeFormat(document.documentElement.lang || "ar", { dateStyle: "medium" }).format(parsed);
}

function setText(selector, value) {
  const el = $(selector);
  if (el) el.textContent = value;
}

const state = {
  reviews: [],
  filter: "all",
  sort: "newest",
  expanded: false,
  lastStatsData: null,
  lastStatsFailed: false
};

function getInitial(name) {
  const trimmed = String(name || "").trim();
  return trimmed ? trimmed.charAt(0) : "ن";
}

function createReviewCard(review, { pending = false } = {}) {
  const card = document.createElement("article");
  card.className = pending ? "review-card spotlight-surface is-pending-local" : "review-card spotlight-surface";

  const top = document.createElement("div");
  top.className = "review-card-top";

  const author = document.createElement("div");
  author.className = "review-author";

  const avatar = document.createElement("span");
  avatar.className = "review-avatar";
  avatar.setAttribute("aria-hidden", "true");
  avatar.textContent = getInitial(review.name);

  const meta = document.createElement("div");
  meta.className = "review-author-meta";

  const nameEl = document.createElement("span");
  nameEl.className = "review-card-name";
  nameEl.textContent = review.name || tr("home.form.defaultGuestName", "زائر أَنْسَقُور");

  const dateEl = document.createElement("small");
  dateEl.className = "review-card-date";
  dateEl.textContent = pending
    ? tr("home.form.pendingDateText", "بانتظار اعتماد المراجعة")
    : formatDateLocalized(review.createdAt);

  meta.append(nameEl, dateEl);
  author.append(avatar, meta);

  const badge = document.createElement("div");
  badge.className = "review-score-badge";

  if (pending) {
    const tag = document.createElement("span");
    tag.className = "review-pending-tag";
    tag.textContent = tr("home.form.pendingTagText", "تقييمك");
    badge.append(tag);
  }

  const stars = document.createElement("span");
  stars.className = "review-card-stars";
  const clamped = Math.max(1, Math.min(5, Number(review.rating) || 5));
  stars.setAttribute("aria-label", tr("home.form.starsAriaLabel", "التقييم " + clamped + " من 5", { rating: clamped }));
  stars.textContent = "★".repeat(clamped) + "☆".repeat(5 - clamped);
  badge.append(stars);

  top.append(author, badge);

  const body = document.createElement("p");
  body.className = "review-card-text";
  body.textContent = review.comment || "";

  card.append(top, body);
  return card;
}

function renderLocalPendingReview(approvedReviews) {
  const slot = $("#pending-review-slot");
  if (!slot) return;
  slot.replaceChildren();
  slot.hidden = true;

  try {
    const raw = localStorage.getItem(PENDING_STORAGE_KEY);
    if (!raw) return;
    const saved = JSON.parse(raw);
    if (!saved || !saved.comment) return;

    const alreadyPublished = Array.isArray(approvedReviews) &&
      approvedReviews.some(item => item.comment === saved.comment);
    const expired = saved.savedAt && (Date.now() - Number(saved.savedAt)) > 7 * 24 * 60 * 60 * 1000;
    if (alreadyPublished || expired) {
      localStorage.removeItem(PENDING_STORAGE_KEY);
      return;
    }

    slot.append(createReviewCard(saved, { pending: true }));
    slot.hidden = false;
  } catch (_) {}
}

function buildEmptyState() {
  const box = document.createElement("div");
  box.className = "reviews-empty-state";

  const stars = document.createElement("span");
  stars.className = "empty-stars";
  stars.setAttribute("aria-hidden", "true");
  stars.textContent = "★★★★★";

  const title = document.createElement("strong");
  title.textContent = tr("home.community.emptyTitle", "مساحتك أولاً… شاركنا تجربتك");

  const message = document.createElement("p");
  message.textContent = tr(
    "home.community.emptyDesc",
    "لم تُعتمد مراجعات عامة بعد. إذا جرّبت التطبيق، يسعدنا أن تكون أول من يكتب تجربته الصادقة للقرّاء."
  );

  const label = document.createElement("span");
  label.className = "suggestion-label";
  label.textContent = tr("home.community.emptyLabel", "مقترحات للكتابة");

  const topics = document.createElement("div");
  topics.className = "feedback-topics";

  [
    [
      tr("home.community.topic1Label", "راحة الخط العثماني"),
      tr("home.community.topic1Prompt", "أعجبتني راحة الخط العثماني وسهولة القراءة في المصحف.")
    ],
    [
      tr("home.community.topic2Label", "مواقيت الصلاة"),
      tr("home.community.topic2Prompt", "مواقيت الصلاة والتنبيهات واضحة ومنضبطة دون إزعاج.")
    ],
    [
      tr("home.community.topic3Label", "الأذكار اليومية"),
      tr("home.community.topic3Prompt", "أذكار الصباح والمساء منظمة وتساعد على المداومة.")
    ]
  ].forEach(([labelText, promptText]) => {
    const button = document.createElement("button");
    button.type = "button";
    button.className = "topic-starter";
    button.dataset.topicPrompt = promptText;
    button.textContent = labelText;
    topics.append(button);
  });

  box.append(stars, title, message, label, topics);
  return box;
}

function getFilteredReviews() {
  let items = state.reviews.slice();

  if (state.filter === "5") items = items.filter(item => item.rating === 5);
  else if (state.filter === "4") items = items.filter(item => item.rating === 4);
  else if (state.filter === "low") items = items.filter(item => item.rating <= 3);
  else if (["1", "2", "3"].includes(state.filter)) {
    const target = Number(state.filter);
    items = items.filter(item => item.rating === target);
  }

  if (state.sort === "highest") {
    items.sort((a, b) => b.rating - a.rating || new Date(b.createdAt) - new Date(a.createdAt));
  } else {
    items.sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt));
  }

  return items;
}

function renderReviewList() {
  const list = $("#reviews-list");
  const moreBtn = $("#reviews-more");
  const toolbar = $("#reviews-toolbar");
  if (!list) return;

  list.replaceChildren();
  renderLocalPendingReview(state.reviews);

  if (state.reviews.length === 0) {
    if (toolbar) toolbar.hidden = true;
    if (moreBtn) moreBtn.hidden = true;
    list.append(buildEmptyState());
    return;
  }

  if (toolbar) toolbar.hidden = false;
  const filtered = getFilteredReviews();

  if (filtered.length === 0) {
    const emptyFilter = document.createElement("p");
    emptyFilter.className = "reviews-empty";
    emptyFilter.textContent = tr("home.community.emptyFilterMsg", "لا توجد مراجعات مطابقة لهذا الفلتر حالياً.");
    list.append(emptyFilter);
    if (moreBtn) moreBtn.hidden = true;
    return;
  }

  const visible = state.expanded ? filtered : filtered.slice(0, INITIAL_VISIBLE);
  visible.forEach(review => list.append(createReviewCard(review)));

  if (moreBtn) {
    const remaining = filtered.length - visible.length;
    if (filtered.length > INITIAL_VISIBLE) {
      moreBtn.hidden = false;
      moreBtn.textContent = remaining > 0
        ? tr("home.community.moreShowCount", "عرض المزيد (" + formatNumber(remaining) + ")", { count: formatNumber(remaining) })
        : tr("home.community.moreLess", "عرض عدد أقل");
    } else {
      moreBtn.hidden = true;
    }
  }
}

function renderBreakdown(breakdown, totalCount) {
  const total = Math.max(0, Number(totalCount) || 0);
  [5, 4, 3, 2, 1].forEach(star => {
    const count = Number((breakdown && (breakdown[star] ?? breakdown[String(star)])) || 0);
    const percent = total > 0 ? Math.round((count / total) * 100) : 0;

    const bar = $('[data-breakdown-bar="' + star + '"]');
    if (bar) bar.style.width = percent + "%";

    const countEl = $('[data-breakdown-count="' + star + '"]');
    if (countEl) countEl.textContent = formatNumber(count);
  });
}

function computeFallbackBreakdown(reviews) {
  const counts = { 5: 0, 4: 0, 3: 0, 2: 0, 1: 0 };
  (reviews || []).forEach(item => {
    const r = Number(item.rating);
    if (r >= 1 && r <= 5) counts[r] += 1;
  });
  return counts;
}

function renderStats(data) {
  state.lastStatsData = data;
  state.lastStatsFailed = false;

  const downloadsText = data.downloads == null ? "—" : formatNumber(data.downloads);
  const count = Number(data.ratingCount || 0);
  const hasRatings = count > 0 && data.ratingAverage != null;
  const avgText = hasRatings ? Number(data.ratingAverage).toFixed(1) : "—";
  const heroRatingText = hasRatings ? Number(data.ratingAverage).toFixed(1) : tr("home.community.heroNewBadge", "جديد");

  setText("#download-count", downloadsText);
  setText("#hero-downloads", downloadsText);
  setText("#rating-average", avgText);
  setText("#hero-rating", heroRatingText);
  setText("#rating-count", formatNumber(count));
  setText("#hero-rating-count", formatNumber(count));
  setText("#reviews-count", tr("home.community.reviewsCounterFormat", formatNumber(count) + " آراء", { count: formatNumber(count) }));

  const meter = $("#rating-stars-meter");
  if (meter) {
    const pct = hasRatings ? Math.max(0, Math.min(100, (Number(data.ratingAverage) / 5) * 100)) : 0;
    meter.style.width = pct.toFixed(1) + "%";
  }

  const caption = $("#rating-caption");
  if (caption) {
    caption.textContent = count > 0
      ? tr("home.community.captionWithCount", "متوسط من " + formatNumber(count) + " تقييم معتمد بعد المراجعة.", { count: formatNumber(count) })
      : tr("home.community.captionEmpty", "بانتظار التقييمات الحقيقية من القرّاء.");
  }

  state.reviews = Array.isArray(data.reviews) ? data.reviews : [];
  const breakdown = data.breakdown || computeFallbackBreakdown(state.reviews);
  renderBreakdown(breakdown, count || state.reviews.length);
  renderReviewList();
}

function renderStatsError() {
  state.lastStatsData = null;
  state.lastStatsFailed = true;

  setText("#download-count", "—");
  setText("#hero-downloads", "—");
  setText("#rating-average", "—");
  setText("#hero-rating", "—");
  setText("#rating-count", formatNumber(0));
  setText("#hero-rating-count", formatNumber(0));
  setText("#reviews-count", tr("home.community.reviewsCounterFormat", formatNumber(0) + " آراء", { count: formatNumber(0) }));
  renderBreakdown({ 5: 0, 4: 0, 3: 0, 2: 0, 1: 0 }, 0);

  const list = $("#reviews-list");
  if (list) {
    list.replaceChildren();
    const message = document.createElement("p");
    message.className = "reviews-empty";
    message.textContent = tr("home.community.loadErrorMsg", "تعذر تحميل الإحصاءات والآراء حالياً. حاول مرة أخرى لاحقاً.");
    list.append(message);
  }
}

async function loadPublicStats() {
  try {
    const response = await fetch(API_BASE + "/api/site-stats", {
      headers: { Accept: "application/json" },
      cache: "no-store"
    });
    if (!response.ok) throw new Error("stats unavailable");
    renderStats(await response.json());
  } catch (_) {
    renderStatsError();
  }
}

function syncToolbarActiveStates() {
  $$("[data-review-filter]").forEach(btn => {
    btn.classList.toggle("is-active", btn.dataset.reviewFilter === state.filter);
  });
  $$("[data-filter-rating]").forEach(row => {
    row.classList.toggle("is-active", row.dataset.filterRating === state.filter);
  });
  $$("[data-review-sort]").forEach(btn => {
    btn.classList.toggle("is-active", btn.dataset.reviewSort === state.sort);
  });
}

$$("[data-review-filter]").forEach(btn => {
  btn.addEventListener("click", () => {
    state.filter = btn.dataset.reviewFilter || "all";
    state.expanded = false;
    syncToolbarActiveStates();
    renderReviewList();
  });
});

$$("[data-filter-rating]").forEach(row => {
  row.addEventListener("click", () => {
    const target = row.dataset.filterRating || "all";
    state.filter = state.filter === target ? "all" : target;
    state.expanded = false;
    syncToolbarActiveStates();
    renderReviewList();
    const list = $("#reviews-list");
    if (list) list.scrollIntoView({ behavior: "smooth", block: "nearest" });
  });
});

$$("[data-review-sort]").forEach(btn => {
  btn.addEventListener("click", () => {
    state.sort = btn.dataset.reviewSort || "newest";
    syncToolbarActiveStates();
    renderReviewList();
  });
});

const moreButton = $("#reviews-more");
if (moreButton) {
  moreButton.addEventListener("click", () => {
    state.expanded = !state.expanded;
    renderReviewList();
  });
}

let refreshFormLocalization = null;

const form = $("#review-form");
if (form) {
  const ratingInputs = $$('input[name="rating"]', form);
  const ratingLabels = $$('.rating-options label', form);
  const meaningEl = $("#rating-meaning");
  const commentEl = $("#review-comment");
  const charCountEl = $("#review-char-count");
  const charHintEl = $("#review-char-hint");

  const paintStars = value => {
    const num = Number(value) || 0;
    const labels = getRatingLabels();
    ratingLabels.forEach(label => {
      const input = label.querySelector("input");
      const starVal = Number(input && input.value);
      label.classList.toggle("is-lit", starVal > 0 && starVal <= num);
    });
    if (meaningEl) {
      meaningEl.textContent = num > 0
        ? labels[num] || tr("home.form.ratingSelectedFallback", "تم الاختيار")
        : tr("home.form.chooseRating", "اختر تقييمك");
    }
  };

  ratingInputs.forEach(input => {
    input.addEventListener("change", () => paintStars(input.value));
    const parentLabel = input.closest("label");
    if (parentLabel) {
      parentLabel.addEventListener("mouseenter", () => paintStars(input.value));
      parentLabel.addEventListener("mouseleave", () => {
        const checked = form.querySelector('input[name="rating"]:checked');
        paintStars(checked ? checked.value : 0);
      });
    }
  });

  const updateCharCounter = () => {
    if (!commentEl || !charCountEl) return;
    const len = Array.from(commentEl.value.trim()).length;
    charCountEl.textContent = len + " / 400";
    if (charHintEl) {
      if (len === 0) {
        charHintEl.textContent = tr("home.form.minCharsHint", "الحد الأدنى 12 حرفاً");
        charHintEl.classList.remove("is-ready");
      } else if (len < 12) {
        const rem = 12 - len;
        charHintEl.textContent = tr("home.form.remainingCharsHint", "متبقي " + rem + " أحرف للحد الأدنى", { count: rem });
        charHintEl.classList.remove("is-ready");
      } else {
        charHintEl.textContent = tr("home.form.readyToSendHint", "جاهز للإرسال ✓");
        charHintEl.classList.add("is-ready");
      }
    }
  };

  refreshFormLocalization = () => {
    const checked = form.querySelector('input[name="rating"]:checked');
    paintStars(checked ? checked.value : 0);
    updateCharCounter();
  };

  const clearStatus = () => {
    const status = $("#review-status");
    status?.classList.remove("is-error", "is-success");
    if (status) status.textContent = "";
  };
  if (commentEl) {
    commentEl.addEventListener("input", () => { updateCharCounter(); clearStatus(); });
    updateCharCounter();
  }
  ratingInputs.forEach(input => input.addEventListener("change", clearStatus));

  document.addEventListener("click", event => {
    const starter = event.target.closest("[data-topic-prompt]");
    if (!starter || !commentEl) return;
    const snippet = starter.dataset.topicPrompt || "";
    const current = commentEl.value.trim();
    commentEl.value = current ? current + " " + snippet : snippet;
    commentEl.value = Array.from(commentEl.value).slice(0, 400).join("");
    updateCharCounter();
    commentEl.focus();
    form.scrollIntoView({ behavior: "smooth", block: "nearest" });
  });

  form.addEventListener("submit", async event => {
    event.preventDefault();
    const button = $("#review-submit");
    const status = $("#review-status");
    const showStatus = (message, type) => {
      if (!status) return;
      status.textContent = message;
      status.classList.toggle("is-error", type === "error");
      status.classList.toggle("is-success", type === "success");
    };
    const selected = form.querySelector('input[name="rating"]:checked');

    if (!selected) {
      showStatus(tr("home.form.errorNoRating", "اختر عدد النجوم أولاً."), "error");
      form.querySelector(".rating-field")?.scrollIntoView({ behavior: "smooth", block: "nearest" });
      return;
    }

    const nameVal = $("#review-name") ? $("#review-name").value.trim() : "";
    const commentVal = commentEl ? commentEl.value.trim() : "";
    const companyVal = $("#review-company") ? $("#review-company").value.trim() : "";
    if (commentVal.length < 12) {
      showStatus("اكتب تعليقاً لا يقل عن 12 حرفاً.", "error");
      commentEl?.focus();
      return;
    }

    // Anonymous review: only the optional display name, rating, comment and honeypot are sent.
    // No account, email address, or contact detail is requested or included in this payload.
    const payload = {
      name: nameVal,
      rating: Number(selected.value),
      comment: commentVal,
      company: companyVal
    };

    if (button) {
      button.disabled = true;
      button.textContent = tr("home.form.submittingBtn", "جارٍ الإرسال…");
    }
    showStatus("", "");

    try {
      const response = await fetch("/api/reviews", {
        method: "POST",
        headers: { "Content-Type": "application/json", Accept: "application/json" },
        body: JSON.stringify(payload)
      });
      const result = await response.json().catch(() => ({}));
      if (!response.ok) throw new Error(result.error || tr("home.form.errorSubmit", "تعذر إرسال التقييم."));

      try {
        localStorage.setItem(
          PENDING_STORAGE_KEY,
          JSON.stringify({
            name: payload.name || tr("home.form.defaultGuestName", "زائر أَنْسَقُور"),
            rating: payload.rating,
            comment: payload.comment,
            savedAt: Date.now()
          })
        );
      } catch (_) {}

      form.reset();
      paintStars(0);
      updateCharCounter();
      renderLocalPendingReview(state.reviews);

      showStatus(tr("home.form.submitSuccess", "شكراً لمشاركتك! وصل تقييمك، وسيظهر للجميع فور مراجعته واعتماده."), "success");
    } catch (error) {
      showStatus((error && error.message) || tr("home.form.errorNetwork", "تعذر إرسال التقييم. تحقق من اتصالك وحاول مجدداً."), "error");
    } finally {
      if (button) {
        button.disabled = false;
        button.textContent = tr("home.form.submitBtn", "إرسال التقييم");
      }
    }
  });
}

window.addEventListener("noor:langchange", () => {
  if (state.lastStatsData) renderStats(state.lastStatsData);
  else if (state.lastStatsFailed) renderStatsError();
  if (refreshFormLocalization) refreshFormLocalization();
});

loadPublicStats();
