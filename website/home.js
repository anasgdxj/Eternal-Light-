(()=>{
  "use strict";
  const root=document.documentElement;
  const body=document.body;
  const header=document.querySelector(".header");
  const nav=document.querySelector("#nav");
  const menu=document.querySelector(".menu");
  const reducedMotion=window.matchMedia?.("(prefers-reduced-motion: reduce)").matches ?? false;

  // Theme, mobile navigation and footer year.
  let saved=null;
  try{saved=localStorage.getItem("anasqor-theme")}catch(_){}
  if(saved==="light"||saved==="dark")root.dataset.theme=saved;
  document.querySelector(".theme")?.addEventListener("click",()=>{
    root.dataset.theme=root.dataset.theme==="dark"?"light":"dark";
    try{localStorage.setItem("anasqor-theme",root.dataset.theme)}catch(_){}
  });
  menu?.addEventListener("click",()=>{
    const open=menu.getAttribute("aria-expanded")!=="true";
    menu.setAttribute("aria-expanded",String(open));
    nav?.classList.toggle("open",open);
    if(header)header.classList.toggle("menu-open",open);
  });
  nav?.querySelectorAll("a").forEach(a=>a.addEventListener("click",()=>{
    menu?.setAttribute("aria-expanded","false");
    nav?.classList.remove("open");
    header?.classList.remove("menu-open");
  }));
  const year=document.querySelector("#year");
  if(year)year.textContent=String(new Date().getFullYear());

  // Scroll progress: scaleX only; RTL fills from the right edge.
  const progress=document.createElement("div");
  progress.className="scroll-progress";
  progress.setAttribute("role","progressbar");
  progress.setAttribute("aria-label","مقدار التمرير في الصفحة");
  progress.setAttribute("aria-valuemin","0");
  progress.setAttribute("aria-valuemax","100");
  const progressFill=document.createElement("span");
  progress.append(progressFill);
  body.append(progress);

  // Mark selected content for reveal; HTML remains visible if JS is unavailable.
  const revealGroups=[
    ".hero-copy,.hero-visual",
    ".proof > div",
    ".section .heading",
    ".features > *",
    ".tools .heading",
    ".tool-list > a",
    ".steps > article",
    ".split > .heading",
    ".principles > article",
    ".faq .heading",
    ".questions > details",
    ".reviews-layout > *",
    ".closing .wrap > *"
  ];
  revealGroups.forEach(selector=>{
    document.querySelectorAll(selector).forEach((el,index)=>{
      el.setAttribute("data-reveal","");
      el.style.setProperty("--reveal-delay",Math.min(index*80,320)+"ms");
    });
  });

  // Reveal once: less work and less visual repetition on mobile.
  if(!reducedMotion && "IntersectionObserver" in window){
    try{
      const revealItems=[...document.querySelectorAll("[data-reveal]")];
      const revealObserver=new IntersectionObserver(entries=>{
        entries.forEach(entry=>{
          if(!entry.isIntersecting)return;
          entry.target.setAttribute("data-revealed","true");
          revealObserver.unobserve(entry.target);
        });
      },{threshold:.12,rootMargin:"0px 0px -7% 0px"});
      revealItems.forEach(el=>revealObserver.observe(el));
      root.classList.add("motion-ready");
    }catch(_){
      root.classList.remove("motion-ready");
      document.querySelectorAll("[data-reveal]").forEach(el=>el.setAttribute("data-revealed","true"));
    }
  }else{
    document.querySelectorAll("[data-reveal]").forEach(el=>el.setAttribute("data-revealed","true"));
  }

  // Counters keep their final HTML values when motion APIs are unavailable.
  const counters=[...document.querySelectorAll(".proof [data-count]")];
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
    const duration=650,start=performance.now();
    const frame=now=>{
      const progressValue=Math.min(1,Math.max(0,(performance.now()-start)/duration));
      const eased=1-Math.pow(1-progressValue,3);
      el.textContent=formatCounter(Math.round(target*eased),pad);
      if(progressValue<1)requestAnimationFrame(frame);
      else el.textContent=formatCounter(target,pad);
    };
    requestAnimationFrame(frame);
  };
  const proof=document.querySelector(".proof");
  if(counters.length){
    if("IntersectionObserver" in window&&proof){
      const counterObserver=new IntersectionObserver(entries=>{
        if(entries.some(entry=>entry.isIntersecting)){
          counters.forEach(animateCounter);
          counterObserver.disconnect();
        }
      },{threshold:.25});
      counterObserver.observe(proof);
    }else counters.forEach(animateCounter);
  }

  // Current section in the primary navigation.
  const navLinks=[...(nav?.querySelectorAll('a[href^="#"]')||[])];
  const navTargets=navLinks.map(link=>document.querySelector(link.getAttribute("href"))).filter(Boolean);
  if("IntersectionObserver" in window && navTargets.length){
    const activeObserver=new IntersectionObserver(entries=>{
      const visible=entries.filter(entry=>entry.isIntersecting).sort((a,b)=>b.intersectionRatio-a.intersectionRatio)[0];
      if(!visible)return;
      navLinks.forEach(link=>{
        const active=link.getAttribute("href")==="#"+visible.target.id;
        if(active)link.setAttribute("aria-current","location");
        else link.removeAttribute("aria-current");
      });
    },{rootMargin:"-28% 0px -62% 0px",threshold:[0,.15,.35,.6]});
    navTargets.forEach(target=>activeObserver.observe(target));
  }

  // Background tone follows the visible section without changing section content.
  if("IntersectionObserver" in window){
    const toneMap=new Map([["tools","paper"],["faq","surface"],["reviews","surface"]]);
    const toneTargets=[...document.querySelectorAll("main > section[id]")];
    const toneObserver=new IntersectionObserver(entries=>{
      const current=entries.filter(entry=>entry.isIntersecting).sort((a,b)=>b.intersectionRatio-a.intersectionRatio)[0];
      if(current)body.dataset.scrollTone=toneMap.get(current.target.id)||"base";
    },{rootMargin:"-35% 0px -45% 0px",threshold:[0,.2,.45]});
    toneTargets.forEach(target=>toneObserver.observe(target));
  }

  // Smooth, lightweight accordion: animate grid rows, not measured pixel heights.
  document.querySelectorAll(".questions details").forEach(details=>{
    const summary=details.querySelector(":scope > summary");
    if(!summary)return;
    const panel=document.createElement("div");
    panel.className="accordion-panel";
    let finishClose=null;
    const inner=document.createElement("div");
    inner.className="accordion-panel-inner";
    let node=summary.nextSibling;
    while(node){const next=node.nextSibling;inner.append(node);node=next;}
    panel.append(inner);
    summary.after(panel);
    summary.setAttribute("aria-expanded",String(details.open));
    if(details.open)details.classList.add("is-expanded");
    summary.addEventListener("click",event=>{
      event.preventDefault();
      if(reducedMotion){
        details.open=!details.open;
        details.classList.toggle("is-expanded",details.open);
        summary.setAttribute("aria-expanded",String(details.open));
        return;
      }
      const currentlyExpanded=details.open&&!details.classList.contains("is-closing");
      if(currentlyExpanded){
        details.classList.remove("is-expanded");
        details.classList.add("is-closing");
        summary.setAttribute("aria-expanded","false");
        finishClose=event=>{
          if(event.propertyName!=="grid-template-rows")return;
          panel.removeEventListener("transitionend",finishClose);
          finishClose=null;
          details.open=false;
          details.classList.remove("is-closing");
        };
        panel.addEventListener("transitionend",finishClose);
      }else{
        if(finishClose){
          panel.removeEventListener("transitionend",finishClose);
          finishClose=null;
        }
        details.open=true;
        details.classList.remove("is-closing");
        requestAnimationFrame(()=>requestAnimationFrame(()=>{
          details.classList.add("is-expanded");
          summary.setAttribute("aria-expanded","true");
        }));
      }
    });
  });

  // One passive scroll listener, one animation-frame update.
  const heroVisual=document.querySelector(".hero-visual");
  let lastY=window.scrollY||0,scrollQueued=false;
  const updateScroll=()=>{
    scrollQueued=false;
    const y=window.scrollY||0;
    const max=Math.max(1,document.documentElement.scrollHeight-window.innerHeight);
    const amount=Math.min(1,Math.max(0,y/max));
    progressFill.style.transform="scaleX("+amount+")";
    progress.setAttribute("aria-valuenow",String(Math.round(amount*100)));

    if(header){
      header.classList.toggle("is-scrolled",y>20);
      if(!reducedMotion){
        const delta=y-lastY;
        if(y<100||delta < -5 || menu?.getAttribute("aria-expanded")==="true"){
          header.classList.remove("is-hidden");
        }else if(delta>5&&y>120){
          header.classList.add("is-hidden");
        }
      }else header.classList.remove("is-hidden");
    }
    if(heroVisual&&!reducedMotion&&y<window.innerHeight*1.25){
      heroVisual.style.setProperty("--hero-parallax-y",Math.min(24,y*.045)+"px");
    }
    lastY=y;
  };
  window.addEventListener("scroll",()=>{
    if(scrollQueued)return;
    scrollQueued=true;
    requestAnimationFrame(updateScroll);
  },{passive:true});
  window.addEventListener("resize",updateScroll,{passive:true});
  updateScroll();
})();