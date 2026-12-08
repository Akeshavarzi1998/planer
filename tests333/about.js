const puppeteer=require('/tmp/work/pt/node_modules/puppeteer-core');
(async()=>{const b=await puppeteer.launch({executablePath:'/usr/bin/google-chrome',args:['--no-sandbox'],headless:'new'}); let f=0;
 for(const [lang,nat] of [['fa',0],['en',1]]){ const p=await b.newPage(); const errs=[]; p.on('pageerror',e=>errs.push(e.message));
 await p.evaluateOnNewDocument((lang,nat)=>{ localStorage.setItem('plannerOnboarded','1'); localStorage.setItem('plannerPrefs',JSON.stringify({lang})); if(nat){ window.PlannerNative={ storeJson:()=>JSON.stringify({store:'myket',version:'3.3.3'}), rateJson:()=>{ window.__rated=1; return '{}'; } }; } }, lang, nat);
 await p.goto('file:///tmp/work/planner/app/src/main/assets/index.html'); await new Promise(r=>setTimeout(r,1500));
 const r=await p.evaluate(async()=>{ document.getElementById('openSettingsBtn').click(); await new Promise(r=>setTimeout(r,400)); const acc=document.getElementById('accAbout'); acc.querySelector('.accHead').click(); await new Promise(r=>setTimeout(r,300));
   const out=[document.getElementById('aboutVer').textContent, document.getElementById('setRateT').textContent, !!acc.querySelector('#setRateBtn')]; document.getElementById('setRateBtn').click(); out.push(!!window.__rated, JSON.parse(localStorage.getItem('plannerRate')||'{}').state); return out; });
 console.log(lang, JSON.stringify(r), errs.length);
 if(lang==='fa' && !(r[0]==='نسخهٔ ۳.۳.۳' && /بازار/.test(r[1]) && r[2])) f++;
 if(lang==='en' && !(r[0]==='Version 3.3.3' && /Myket/.test(r[1]) && r[3] && r[4]==='done')) f++; if(errs.length) f++; await p.close(); }
 console.log(f?'FAIL':'ALL PASS'); await b.close(); })();
