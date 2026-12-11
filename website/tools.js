(() => {
  "use strict";
  const $ = (s) => document.querySelector(s);
  const page = document.body.dataset.page;
  const status = $("#status");
  const say = (message, error = false) => { if (status) { status.textContent = message; status.style.color = error ? "#ffb4a9" : ""; } };
  if (page === "prayer") {
    const form = $("#prayer-form");
    const button = $("#load-times");
    const names = [["Fajr","الفجر"],["Sunrise","الشروق"],["Dhuhr","الظهر"],["Asr","العصر"],["Maghrib","المغرب"],["Isha","العشاء"]];
    const cleanTime = value => String(value || "").split(" ")[0].slice(0,5);
    form?.addEventListener("submit", async event => {
      event.preventDefault();
      const city = $("#city").value.trim();
      const country = $("#country").value.trim();
      if (!city || !country) { say("أدخل المدينة والدولة أولاً.", true); return; }
      button.disabled = true;
      say("جارٍ جلب المواقيت...");
      try {
        const date = new Intl.DateTimeFormat("en-GB", {day:"2-digit",month:"2-digit",year:"numeric"}).format(new Date()).replaceAll("/","-");
        const url = new URL("https://api.aladhan.com/v1/timingsByCity/" + date);
        url.search = new URLSearchParams({city,country,method:$("#method")?.value || "13"}).toString();
        const response = await fetch(url, {headers:{Accept:"application/json"},cache:"no-store"});
        if (!response.ok) throw new Error("تعذر الاتصال بمصدر المواقيت.");
        const payload = await response.json();
        if (payload.code !== 200 || !payload.data?.timings) throw new Error("لم نعثر على مواقيت لهذه المدينة. تحقق من الاسم.");
        const timings = payload.data.timings;
        $("#times").replaceChildren(...names.map(([key,label]) => {
          const item = document.createElement("div"); item.className = "time";
          const time = document.createElement("strong"); time.textContent = cleanTime(timings[key]);
          const title = document.createElement("span"); title.textContent = label;
          item.append(time,title); return item;
        }));
        $("#result-title").textContent = payload.data.date?.readable ? "مواقيت " + city + " — " + payload.data.date.readable : "مواقيت " + city;
        say("المصدر: خدمة AlAdhan. قد تختلف طريقة الحساب أو التوقيت المحلي عن إعدادات بلدك؛ راجع الجهة الرسمية المحلية.");
      } catch (error) { say(error.message || "حدث خطأ غير متوقع. حاول مجدداً.", true); }
      finally { button.disabled = false; }
    });
  }
  if (page === "qibla") {
    const button = $("#find-qibla");
    const toRad = n => n * Math.PI / 180;
    const toDeg = n => (n * 180 / Math.PI + 360) % 360;
    button?.addEventListener("click", () => {
      if (!("geolocation" in navigator)) { say("المتصفح لا يدعم تحديد الموقع.", true); return; }
      button.disabled = true; say("بانتظار إذن الموقع من جهازك...");
      navigator.geolocation.getCurrentPosition(position => {
        const lat = position.coords.latitude, lon = position.coords.longitude;
        const kaabaLat = 21.422487, kaabaLon = 39.826206;
        const dLon = toRad(kaabaLon - lon);
        const y = Math.sin(dLon);
        const x = Math.cos(toRad(lat))*Math.tan(toRad(kaabaLat))-Math.sin(toRad(lat))*Math.cos(dLon);
        const bearing = toDeg(Math.atan2(y,x));
        $("#bearing").textContent = bearing.toFixed(1) + "°";
        $("#needle").style.transform = "rotate(" + bearing + "deg)";
        $("#qibla-result").hidden = false;
        say("حُسب الاتجاه على جهازك. لم نرسل إحداثيات موقعك إلى خوادم نور للأبد.");
        button.disabled = false;
      }, error => {
        const messages = {1:"رفضت إذن الموقع. يمكنك السماح به من إعدادات المتصفح.",2:"تعذر تحديد موقعك حالياً.",3:"انتهت مهلة تحديد الموقع. حاول مجدداً."};
        say(messages[error.code] || "تعذر تحديد الموقع.", true); button.disabled = false;
      }, {enableHighAccuracy:true,timeout:15000,maximumAge:60000});
    });
  }
  if (page === "tasbih") {
    const key = "noor-web-tasbih-v1";
    let count = 0;
    try { count = Math.max(0, Number(localStorage.getItem(key)) || 0); } catch (_) {}
    const output = $("#count");
    const render = () => { output.textContent = new Intl.NumberFormat("ar").format(count); };
    $("#increment")?.addEventListener("click", () => { count += 1; render(); try { localStorage.setItem(key,String(count)); } catch (_) {} });
    $("#reset")?.addEventListener("click", () => { count = 0; render(); try { localStorage.setItem(key,"0"); } catch (_) {} say("تم تصفير العداد على هذا الجهاز."); });
    render();
  }
})();