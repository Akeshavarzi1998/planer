const puppeteer=require('/tmp/work/pt/node_modules/puppeteer-core'); const fs=require('fs');
const DEMO=fs.readFileSync('/tmp/work/demo/demo-seed.js','utf8'); let f=0; const ok=(c,m)=>{ console.log((c?'PASS ':'FAIL ')+m); if(!c) f++; };
(async()=>{const b=await puppeteer.launch({executablePath:'/usr/bin/google-chrome',args:['--no-sandbox'],headless:'new'});
 // 1. upgrade: old expanded format loads, is re-saved packed, nothing lost
 let p=await b.newPage(); const errs=[]; p.on('pageerror',e=>errs.push(e.message));
 await p.evaluateOnNewDocument(d=>{ eval(d); localStorage.setItem('plannerOnboarded','1'); },DEMO);
 await p.goto('file:///tmp/work/planner/app/src/main/assets/index.html'); await new Promise(r=>setTimeout(r,1500));
 let r=await p.evaluate(async()=>{ const before=JSON.stringify(Object.keys(entries).sort().map(k=>[k,entries[k]]));
   const raw0=localStorage.getItem('plannerEntries'); const wasPacked=/"ep":/.test(raw0);
   await saveAll(); const raw=localStorage.getItem('plannerEntries'); const d=JSON.parse(raw);
   const E=unpackEntries(d.ep); const after=JSON.stringify(Object.keys(E).sort().map(k=>[k,E[k]]));
   return { same: before===after, n:Object.keys(entries).length, runs:d.ep.length, hasEntries:'entries' in d, oldMB:(JSON.stringify(Object.assign({},d,{ep:undefined,entries})).length/1e6).toFixed(2), newMB:(raw.length/1e6).toFixed(2), wasPacked }; });
 ok(r.same && !r.hasEntries, 'round trip lossless '+JSON.stringify(r));
 // edge: adjacent identical tasks, hour/midnight boundaries, odd keys
 r=await p.evaluate(()=>{ const E={'2026-01-01-23-50':{text:'a'},'2026-01-01-23-55':{text:'a'},'2026-01-02-0-0':{text:'a'},'2026-01-01-9-55':{text:'b',done:true},'2026-01-01-10-0':{text:'b',done:true},'2026-01-01-10-5':{text:'b',done:false},'2026-01-01-10-10':{text:'b',done:false,cl:[1,2]}};
   const P=packEntries(E), U=unpackEntries(JSON.parse(JSON.stringify(P))); const s=o=>JSON.stringify(Object.keys(o).sort().map(k=>[k,o[k]]));
   U['2026-01-01-10-5'].done=true; const indep=U['2026-01-01-10-0'].done===true && E['2026-01-01-10-5'].done===false; U['2026-01-01-10-5'].done=false;
   return { same:s(E)===s(U), runs:P.length, indep }; });
 ok(r.same && r.runs===5, 'edge cases '+JSON.stringify(r));
 // reload keeps everything
 const n0=await p.evaluate(()=>Object.keys(entries).length); await p.reload(); await new Promise(r=>setTimeout(r,1500));
 const n1=await p.evaluate(()=>Object.keys(entries).length); ok(n0===n1 && n0>0, 'reload keeps '+n0+'='+n1);
 // backup export still plain entries
 r=await p.evaluate(()=>{ const o=backupObject(); return !!o.entries && Object.keys(o.entries).length; }); ok(r===n1, 'backup has plain entries');
 ok(errs.length===0,'no errors '+errs.join('|')); await p.close();
 console.log(f?'FAILURES '+f:'ALL PASS'); await b.close(); })();
