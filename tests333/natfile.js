// 3.3.4: data copy in a native file: migration, newer-wins, and quota-full saving
const puppeteer=require('/tmp/work/pt/node_modules/puppeteer-core'); const fs=require('fs');
const DEMO=fs.readFileSync('/tmp/work/demo/demo-seed.js','utf8'); let f=0; const ok=(c,m)=>{ console.log((c?'PASS ':'FAIL ')+m); if(!c) f++; };
(async()=>{const b=await puppeteer.launch({executablePath:'/usr/bin/google-chrome',args:['--no-sandbox'],headless:'new'});
 const p=await b.newPage(); const errs=[]; p.on('pageerror',e=>errs.push(e.message));
 // fake native file kept in sessionStorage so it survives reloads
 await p.evaluateOnNewDocument(d=>{ eval(d); localStorage.setItem('plannerOnboarded','1');
   window.PlannerNative = Object.assign(window.PlannerNative||{}, { dataWrite:j=>{ sessionStorage.setItem('natFile', j); return 'ok'; }, dataRead:()=>sessionStorage.getItem('natFile')||'' }); }, DEMO);
 await p.goto('file:///tmp/work/planner/app/src/main/assets/index.html'); await new Promise(r=>setTimeout(r,1500));
 let r=await p.evaluate(()=>({ file: (sessionStorage.getItem('natFile')||'').length, n:Object.keys(entries).length }));
 ok(r.file>1000 && r.n>0, 'first start after update writes the app file '+JSON.stringify(r));
 // WebView copy lost/stale: file is newer → used
 r=await p.evaluate(async()=>{ entries['2026-12-08-9-0']={text:'فقط در فایل'}; await saveAll(); const d=JSON.parse(localStorage.getItem('plannerEntries')); d.savedAt=1; d.ep=[]; localStorage.setItem('plannerEntries', JSON.stringify(d)); return 1; });
 await p.reload(); await new Promise(r=>setTimeout(r,1500));
 r=await p.evaluate(()=>!!entries['2026-12-08-9-0'] && Object.keys(entries).length); ok(r>1, 'newer app file wins over a stale WebView copy');
 // WebView storage full: saving still succeeds through the file, and data survives reload
 r=await p.evaluate(async()=>{ const LS=localStorage, real=LS.setItem; LS.setItem=function(k,v){ if(k==='plannerEntries') throw new Error('QuotaExceeded'); return real.call(this,k,v); };
   entries['2026-12-08-10-0']={text:'بعد از پر شدن'}; await saveAll(); const st=document.getElementById('saveStatus'); LS.setItem=real; const lsHas=JSON.parse(localStorage.getItem('plannerEntries')).ep.some(r=>r[0]==='2026-12-08-10-0'); return (st ? st.style.display : 'none')+'|'+lsHas; });
 ok(r==='none|false', 'no error when only the WebView storage is full ('+r+')');
 await p.reload(); await new Promise(r=>setTimeout(r,1500));
 r=await p.evaluate(()=>!!entries['2026-12-08-10-0']); ok(r, 'task saved while WebView storage was full is there after reload');
 ok(errs.length===0,'no errors '+errs.join('|'));
 console.log(f?'FAILURES '+f:'ALL PASS'); await b.close(); })();
