(()=>{"use strict";const root=document.documentElement;let saved=null;try{saved=localStorage.getItem("anasqor-theme")}catch{}if(saved==="light"||saved==="dark")root.dataset.theme=saved;document.querySelector(".theme")?.addEventListener("click",()=>{root.dataset.theme=root.dataset.theme==="dark"?"light":"dark";try{localStorage.setItem("anasqor-theme",root.dataset.theme)}catch{}});const menu=document.querySelector(".menu"),nav=document.querySelector("#nav");menu?.addEventListener("click",()=>{const open=menu.getAttribute("aria-expanded")!=="true";menu.setAttribute("aria-expanded",String(open));nav?.classList.toggle("open",open)});nav?.querySelectorAll("a").forEach(a=>a.addEventListener("click",()=>{menu?.setAttribute("aria-expanded","false");nav.classList.remove("open")}));document.querySelector("#year").textContent=String(new Date().getFullYear());})();
// ANASQOR editorial homepage interactions.

// Preview deployment trigger.

// Preview-only deployment verification marker.

// Preview trigger after branch allowlist update.
