(() => {
"use strict";
const locales=window.NoorVerseLocales||{};
const supported=["ar","tr","en","de","fr","id","ur"];
const params=new URLSearchParams(location.search);
const fromUrl=(params.get("lang")||"").toLowerCase().split("-")[0];
let lang=supported.includes(fromUrl)?fromUrl:"";
if(!lang){try{const saved=localStorage.getItem("noor-site-lang");if(supported.includes(saved))lang=saved;}catch(_){}}
if(!lang)lang="en";
const root=document.documentElement;
const page=document.body.dataset.versePage||"directory";
const ids=["kursi","ikhlas","falaq","nas"];
const text={
kursi:"ٱللَّهُ لَآ إِلَـٰهَ إِلَّا هُوَ ٱلْحَىُّ ٱلْقَيُّومُ ۚ لَا تَأْخُذُهُۥ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُۥ مَا فِى ٱلسَّمَـٰوَٰتِ وَمَا فِى ٱلْأَرْضِ ۗ مَن ذَا ٱلَّذِى يَشْفَعُ عِندَهُۥٓ إِلَّا بِإِذْنِهِۦ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَىْءٍ مِّنْ عِلْمِهِۦٓ إِلَّا بِمَا شَآءَ ۚ وَسِعَ كُرْسِيُّهُ ٱلسَّمَـٰوَٰتِ وَٱلْأَرْضَ ۖ وَلَا يَـُٔودُهُۥ حِفْظُهُمَا ۚ وَهُوَ ٱلْعَلِىُّ ٱلْعَظِيمُ",
ikhlas:"بِسْمِ ٱللَّهِ ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ\nقُلْ هُوَ ٱللَّهُ أَحَدٌ\nٱللَّهُ ٱلصَّمَدُ\nلَمْ يَلِدْ وَلَمْ يُولَدْ\nوَلَمْ يَكُن لَّهُۥ كُفُوًا أَحَدٌۢ",
falaq:"بِسْمِ ٱللَّهِ ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ\nقُلْ أَعُوذُ بِرَبِّ ٱلْفَلَقِ\nمِن شَرِّ مَا خَلَقَ\nوَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ\nوَمِن شَرِّ ٱلنَّفَّـٰثَـٰتِ فِى ٱلْعُقَدِ\nوَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ",
nas:"بِسْمِ ٱللَّهِ ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ\nقُلْ أَعُوذُ بِرَبِّ ٱلنَّاسِ\nمَلِكِ ٱلنَّاسِ\nإِلَـٰهِ ٱلنَّاسِ\nمِن شَرِّ ٱلْوَسْوَاسِ ٱلْخَنَّاسِ\nٱلَّذِى يُوَسْوِسُ فِى صُدُورِ ٱلنَّاسِ\nمِنَ ٱلْجِنَّةِ وَٱلنَّاسِ"
};
const locale=()=>locales[lang]||locales.en;
const tr=(key)=>key.split(".").reduce((o,k)=>o?.[k],locale())||key;
const set=(selector,value)=>{const el=document.querySelector(selector);if(el)el.textContent=value;};
const meta=(selector,value)=>{const el=document.querySelector(selector);if(el&&value)el.setAttribute("content",value);};
function apply(){
const l=locale();root.lang=lang;root.dir=lang==="ar"||lang==="ur"?"rtl":"ltr";
document.querySelectorAll("[data-verse-i18n]").forEach(el=>{const key=el.dataset.verseI18n;el.textContent=tr(key);});
const select=document.querySelector("[data-tool-language]");if(select){select.value=lang;select.setAttribute("aria-label",lang==="ar"?"لغة الصفحة":"Page language");}
const title=page==="directory"?l.directoryTitle:l.verse[page]+" — Noor Al-Abad";
const description=page==="directory"?l.directoryDescription:(l.verse[page]+" · "+l.refs[page]+" · "+l.shareDescription);
document.title=title;meta('meta[name="description"]',description);meta('meta[property="og:title"]',title);meta('meta[property="og:description"]',description);meta('meta[name="twitter:title"]',title);meta('meta[name="twitter:description"]',description);
const canonical=document.querySelector('link[rel="canonical"]');if(canonical){const url=canonical.href;const clean=new URL(url);clean.search="";if(lang!=="ar")clean.searchParams.set("lang",lang);canonical.href=clean.toString();meta('meta[property="og:url"]',clean.toString());}
document.querySelectorAll("[data-verse-reference]").forEach(ref=>{if(page!=="directory")ref.textContent=l.refs[page];});
const name=document.querySelector("[data-verse-name]");if(name&&page!=="directory")name.textContent=l.verse[page];
const structured=document.querySelector('script[type="application/ld+json"]');if(structured){try{const data=JSON.parse(structured.textContent);data.name=title;data.description=description;data.inLanguage=lang;structured.textContent=JSON.stringify(data);}catch(_){}}
}
document.querySelector("[data-tool-language]")?.addEventListener("change",event=>{lang=event.target.value;if(!supported.includes(lang))lang="en";try{localStorage.setItem("noor-site-lang",lang);}catch(_){}const url=new URL(location.href);url.searchParams.set("lang",lang);location.href=url.toString();});
document.querySelector("[data-verse-copy]")?.addEventListener("click",async()=>{const value=text[page]+"\n"+locale().refs[page]+"\nhttps://tanzil.net";const status=document.querySelector("[data-verse-status]");try{await navigator.clipboard.writeText(value);status.textContent=locale().copied;}catch(_){status.textContent=locale().copyError;}});
if(page!=="directory"){const output=document.querySelector("[data-verse-text]");if(output)output.textContent=text[page];}
apply();
})();