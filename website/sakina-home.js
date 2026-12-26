(() => {
 "use strict";
 const root=document.documentElement,toggle=document.getElementById("sakina-theme-toggle"),themeColor=document.getElementById("sakina-theme-color"),periodLabel=document.getElementById("sakina-period-label");
 const modes=new Set(["auto","dark","light"]),labels={ar:{auto:"المظهر التلقائي حسب وقت اليوم",dark:"المظهر الليلي",light:"المظهر النهاري"},en:{auto:"Automatic appearance based on local time",dark:"Dark appearance",light:"Light appearance"}};
 const periods={ar:{tahajjud:"وقت السَّحَر",dawn:"بدايات الفجر",morning:"صباحٌ هادئ",day:"ضياء النهار",sunset:"وهج الغروب",night:"سكون الليل"},en:{tahajjud:"Before dawn",dawn:"First light",morning:"Quiet morning",day:"Daylight",sunset:"Sunset glow",night:"Night stillness"}};
 const colors={tahajjud:"#0e1916",dawn:"#eee8da",morning:"#f1eee4",day:"#e7ede3",sunset:"#29221f",night:"#0e1916"};
 let mode="auto";try{const saved=localStorage.getItem("sakina-theme-mode");if(modes.has(saved))mode=saved}catch(_){}
 function getPeriod(h){if(h<4)return"tahajjud";if(h<6)return"dawn";if(h<11)return"morning";if(h<16)return"day";if(h<19)return"sunset";return"night"}
 function updatePeriod(){const period=getPeriod(new Date().getHours());root.dataset.sakinaTime=period;const lang=root.lang==="en"?"en":"ar";if(periodLabel)periodLabel.textContent=periods[lang][period];if(themeColor)themeColor.content=mode==="dark"?"#0e1916":mode==="light"?"#f0ede3":colors[period]}
 function applyMode(){root.dataset.sakinaTheme=mode;const lang=root.lang==="en"?"en":"ar";if(toggle){toggle.textContent=mode==="auto"?"◐":mode==="dark"?"☾":"☼";toggle.title=labels[lang][mode];toggle.setAttribute("aria-label",labels[lang][mode]);toggle.setAttribute("aria-pressed",String(mode!=="auto"))}updatePeriod()}
 toggle?.addEventListener("click",()=>{mode=mode==="auto"?"dark":mode==="dark"?"light":"auto";try{localStorage.setItem("sakina-theme-mode",mode)}catch(_){}applyMode()});
 window.addEventListener("storage",e=>{if(e.key==="sakina-theme-mode"&&modes.has(e.newValue)){mode=e.newValue;applyMode()}});
 document.addEventListener("visibilitychange",()=>{if(!document.hidden)updatePeriod()});window.addEventListener("focus",updatePeriod,{passive:true});
 applyMode();window.setInterval(updatePeriod,15*60*1000);
})();