const puppeteer=require('/tmp/work/pt/node_modules/puppeteer-core');
(async()=>{const b=await puppeteer.launch({executablePath:'/usr/bin/google-chrome',args:['--no-sandbox'],headless:'new'}); let f=0;
 for(const lock of [0,1]){ const p=await b.newPage(); const errs=[]; p.on('pageerror',e=>errs.push(e.message));
 await p.evaluateOnNewDocument(l=>{ if(!sessionStorage.getItem('x')){ localStorage.clear(); sessionStorage.setItem('x',1);} localStorage.setItem('plannerOnboarded','1'); if(l) localStorage.setItem('plannerPassHash','abc'); window.__log=[]; new MutationObserver(()=>{ const a=document.querySelector('.view.active'); window.__log.push(document.documentElement.className+'/'+(a?a.id:'')); }).observe(document,{subtree:true,attributes:true,attributeFilter:['class']}); }, lock);
 const st=[]; p.on('domcontentloaded',async()=>{ st.push(await p.evaluate(()=>document.documentElement.className).catch(()=>'?')); });
 await p.goto('file:///tmp/work/planner/app/src/main/assets/index.html'); await new Promise(r=>setTimeout(r,1200));
 const end=await p.evaluate(()=>[document.documentElement.className, getComputedStyle(document.body).visibility, document.querySelector('.view.active')?.id, document.documentElement.style.background]);
 console.log([...new Set(await p.evaluate(()=>window.__log))].join(' ; '));console.log('lock',lock,'atDCL',st.join(','),'end',JSON.stringify(end),'errs',errs.length);
 const lg=await p.evaluate(()=>window.__log); if(lock===0 && (!/^booting/.test(lg[0]||'') || end[1]!=='visible' || end[3])) f++; if(lock===1 && lg.some(x=>/booting/.test(x))) f++; await p.close(); }
 console.log(f?'FAIL':'ALL PASS'); await b.close(); })();
