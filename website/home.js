(()=> {
  "use strict";
  const root=document.documentElement;
  let saved=null;
  try{saved=localStorage.getItem("anasqor-theme")}catch(_){}
  if(saved==="light"||saved==="dark")root.dataset.theme=saved;
  document.querySelector(".theme")?.addEventListener("click",()=>{
    root.dataset.theme=root.dataset.theme==="dark"?"light":"dark";
    try{localStorage.setItem("anasqor-theme",root.dataset.theme)}catch(_){}
  });
  const menu=document.querySelector(".menu");
  const nav=document.querySelector("#nav");
  menu?.addEventListener("click",()=>{
    const open=menu.getAttribute("aria-expanded")!=="true";
    menu.setAttribute("aria-expanded",String(open));
    nav?.classList.toggle("open",open);
  });
  nav?.querySelectorAll("a").forEach(a=>a.addEventListener("click",()=>{
    menu?.setAttribute("aria-expanded","false");
    nav?.classList.remove("open");
  }));
  const year=document.querySelector("#year");
  if(year)year.textContent=String(new Date().getFullYear());

  // The HTML contains the final factual value; animation never becomes the only way to see it.
  const counters=[...document.querySelectorAll(".proof [data-count]")];
  const reducedMotion=window.matchMedia?.("(prefers-reduced-motion: reduce)").matches;
  const formatCounter=(value,pad)=>String(value).padStart(pad,"0");
  const animateCounter=el=>{
    if(el.dataset.counted==="true")return;
    el.dataset.counted="true";
    const target=Math.max(0,Number(el.dataset.count)||0);
    const pad=Math.max(0,Number(el.dataset.countPad)||0);
    if(reducedMotion||typeof requestAnimationFrame!=="function"){
      el.textContent=formatCounter(target,pad);
      return;
    }
    const duration=650;
    const start=performance.now();
    const frame=now=>{
      const progress=Math.min(1,(now-start)/duration);
      const eased=1-Math.pow(1-progress,3);
      el.textContent=formatCounter(Math.round(target*eased),pad);
      if(progress<1)requestAnimationFrame(frame);
      else el.textContent=formatCounter(target,pad);
    };
    requestAnimationFrame(frame);
  };
  const proof=document.querySelector(".proof");
  if(counters.length){
    if("IntersectionObserver"in window&&proof){
      const observer=new IntersectionObserver(entries=>{
        if(entries.some(entry=>entry.isIntersecting)){
          counters.forEach(animateCounter);
          observer.disconnect();
        }
      },{threshold:.25});
      observer.observe(proof);
    }else{
      counters.forEach(animateCounter);
    }
  }
})();