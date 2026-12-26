(() => {
  const toggle=document.querySelector("[data-menu-toggle]");
  const nav=document.querySelector("[data-main-nav]");
  toggle?.addEventListener("click",()=>{
    const open=toggle.getAttribute("aria-expanded")!=="true";
    toggle.setAttribute("aria-expanded",String(open));
    nav?.classList.toggle("open",open);
  });
  document.querySelectorAll("[data-year]").forEach(node=>node.textContent=String(new Date().getFullYear()));
  const grid=document.querySelector("[data-plans-grid]");
  if(grid){
    const money=(cents,currency)=>new Intl.NumberFormat("en-US",{style:"currency",currency:currency||"USD"}).format(Number(cents||0)/100);
    fetch("/api/plans",{headers:{Accept:"application/json"}}).then(async response=>{
      const data=await response.json().catch(()=>({}));
      if(!response.ok)throw new Error(data.error||"تعذر تحميل الباقات حالياً.");
      return data;
    }).then(data=>{
      grid.replaceChildren();
      (Array.isArray(data.plans)?data.plans:[]).forEach((plan,index)=>{
        const card=document.createElement("article");card.className="plan-card"+(index===2?" featured":"");
        const badge=document.createElement("span");badge.className="plan-badge";badge.textContent=plan.badgeAr||"سكينة";
        const title=document.createElement("h2");title.textContent=plan.nameAr||"سكينة";
        const price=document.createElement("div");price.className="plan-price";price.textContent=money(plan.priceCents,plan.currency);
        const cycle=document.createElement("div");cycle.className="plan-cycle";cycle.textContent=plan.billingCycle==="free"?"دون رسوم":plan.billingCycle==="lifetime"?"دفعة واحدة":plan.billingCycle==="yearly"?"سنوياً":"شهرياً";
        const description=document.createElement("p");description.className="plan-description";description.textContent=plan.descriptionAr||"";
        const list=document.createElement("ul");list.className="plan-features";
        (Array.isArray(plan.features)?plan.features:[]).forEach(feature=>{const li=document.createElement("li");li.textContent=feature.titleAr||"";list.append(li);});
        let action;
        if(plan.code==="free"){
          action=document.createElement("a");action.className="button";action.href="/downloads/app-release.apk";action.textContent="تنزيل سكينة";
        }else{
          action=document.createElement("button");action.className="button";action.type="button";action.dataset.planCode=plan.code;action.disabled=!data.paymentGateway?.enabled;action.textContent=data.paymentGateway?.enabled?"اشترك الآن":"الدفع غير مفعّل حالياً";
        }
        card.append(badge,title,price,cycle,description,list,action);grid.append(card);
      });
      const status=document.querySelector("[data-plans-status]");
      if(status)status.textContent=data.paymentGateway?.enabled?"بوابة الدفع مفعّلة.":"الأسعار معروضة للشفافية فقط. الدفع غير مفعّل حالياً ولن يتم تحصيل أي مبلغ.";
    }).catch(error=>{const status=document.querySelector("[data-plans-status]");if(status)status.textContent=error.message||"تعذر تحميل الأسعار.";});
  }
  const form=document.querySelector("[data-contact-form]");
  form?.addEventListener("submit",async event=>{
    event.preventDefault();
    const status=form.querySelector("[data-form-status]");
    const button=form.querySelector('button[type="submit"]');
    status.textContent="جارٍ إرسال الرسالة…";button.disabled=true;
    try{
      const payload=Object.fromEntries(new FormData(form).entries());
      const response=await fetch("/api/contact",{method:"POST",headers:{"Content-Type":"application/json",Accept:"application/json"},body:JSON.stringify(payload)});
      const result=await response.json().catch(()=>({}));
      if(!response.ok)throw new Error(result.error||"تعذر إرسال الرسالة.");
      form.reset();status.textContent=result.message||"وصلت رسالتك بنجاح.";
    }catch(error){status.textContent=error.message||"تعذر إرسال الرسالة حالياً.";}
    finally{button.disabled=false;}
  });
})();