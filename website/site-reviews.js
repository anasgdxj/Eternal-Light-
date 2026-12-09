const API_BASE = "";
const $ = (selector, root = document) => root.querySelector(selector);
const number = value => new Intl.NumberFormat("ar").format(Number(value) || 0);

function renderStats(data) {
  $("#download-count").textContent = number(data.downloads);
  $("#rating-average").textContent = data.ratingAverage == null ? "—" : Number(data.ratingAverage).toFixed(1);
  $("#rating-count").textContent = number(data.ratingCount);
  $("#reviews-count").textContent = number(data.ratingCount) + " آراء";
  const ratingCaption = $("#rating-caption");
  if (ratingCaption) {
    ratingCaption.textContent = Number(data.ratingCount) > 0
      ? number(data.ratingCount) + " تقييماً حقيقياً بعد المراجعة."
      : "بانتظار أول تقييم حقيقي — كن أنت البداية.";
  }
  const list = $("#reviews-list");
  list.replaceChildren();

  if (!Array.isArray(data.reviews) || data.reviews.length === 0) {
    const state = document.createElement("div");
    state.className = "reviews-empty-state";
    const stars = document.createElement("span");
    stars.className = "empty-stars";
    stars.setAttribute("aria-hidden", "true");
    stars.textContent = "★★★★★";
    const title = document.createElement("strong");
    title.textContent = "مساحتك أولاً… شاركنا تجربتك";
    const message = document.createElement("p");
    message.textContent = "لم تصلنا مراجعات منشورة بعد. كن من أوائل من يقيّمون نُور الأَبَد ويساعدوننا على تطويره.";
    const label = document.createElement("span");
    label.className = "suggestion-label";
    label.textContent = "أفكار يمكنك الحديث عنها";
    const topics = document.createElement("div");
    topics.className = "feedback-topics";
    ["سهولة قراءة المصحف", "مواقيت الصلاة", "الأذكار اليومية"].forEach(topic => {
      const chip = document.createElement("span");
      chip.textContent = topic;
      topics.append(chip);
    });
    state.append(stars, title, message, label, topics);
    list.append(state);
    return;
  }

  data.reviews.forEach(review => {
    const card = document.createElement("article");
    card.className = "review-card";
    const top = document.createElement("div");
    top.className = "review-card-top";
    const identity = document.createElement("div");
    const name = document.createElement("span");
    name.className = "review-card-name";
    name.textContent = review.name || "زائر نُور الأَبَد";
    const date = document.createElement("small");
    date.className = "review-card-date";
    const parsed = new Date(review.createdAt);
    date.textContent = Number.isNaN(parsed.getTime()) ? "" : new Intl.DateTimeFormat("ar", {dateStyle:"medium"}).format(parsed);
    identity.append(name, date);
    const stars = document.createElement("span");
    stars.className = "review-card-stars";
    stars.setAttribute("aria-label", "التقييم " + review.rating + " من 5");
    stars.textContent = "★".repeat(review.rating) + "☆".repeat(5 - review.rating);
    top.append(identity, stars);
    const comment = document.createElement("p");
    comment.className = "review-card-text";
    comment.textContent = review.comment;
    card.append(top, comment);
    list.append(card);
  });
}

async function loadPublicStats() {
  try {
    const response = await fetch(API_BASE + "/api/site-stats", {headers:{Accept:"application/json"}, cache:"no-store"});
    if (!response.ok) throw new Error("stats unavailable");
    renderStats(await response.json());
  } catch (_) {
    $("#download-count").textContent = "—";
    $("#rating-average").textContent = "—";
    $("#rating-count").textContent = "—";
    $("#reviews-count").textContent = "—";
    const list = $("#reviews-list");
    list.replaceChildren();
    const message = document.createElement("p");
    message.className = "reviews-empty";
    message.textContent = "تعذر تحميل الإحصاءات والآراء حالياً. حاول مرة أخرى لاحقاً.";
    list.append(message);
  }
}

const form = $("#review-form");
if (form) {
  form.addEventListener("submit", async event => {
    event.preventDefault();
    const button = $("#review-submit");
    const status = $("#review-status");
    const selected = form.querySelector('input[name="rating"]:checked');
    if (!selected) {
      status.textContent = "اختر عدد النجوم أولاً.";
      status.classList.add("is-error");
      return;
    }
    const payload = {
      name: $("#review-name").value.trim(),
      rating: Number(selected.value),
      comment: $("#review-comment").value.trim(),
      company: $("#review-company").value.trim()
    };
    button.disabled = true;
    button.textContent = "جارٍ الإرسال…";
    status.classList.remove("is-error");
    status.textContent = "";
    try {
      const response = await fetch("/api/reviews", {
        method: "POST",
        headers: {"Content-Type":"application/json", Accept:"application/json"},
        body: JSON.stringify(payload)
      });
      const result = await response.json().catch(() => ({}));
      if (!response.ok) throw new Error(result.error || "تعذر إرسال التقييم.");
      form.reset();
      status.textContent = "وصل تقييمك بنجاح. سيظهر بعد مراجعته واعتماده.";
    } catch (error) {
      status.textContent = error.message || "تعذر إرسال التقييم. تحقق من اتصالك وحاول مجدداً.";
      status.classList.add("is-error");
    } finally {
      button.disabled = false;
      button.textContent = "إرسال التقييم";
    }
  });
}
loadPublicStats();
