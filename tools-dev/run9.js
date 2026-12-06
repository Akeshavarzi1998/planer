const puppeteer=require('/tmp/work/pt/node_modules/puppeteer-core'); const fs=require('fs');
const NATIVE=fs.readFileSync(__dirname+'/native_mock.js','utf8');
const APP='file:///tmp/work/planner/app/src/main/assets/index.html', DEMO=fs.readFileSync('/tmp/work/demo/demo-seed.js','utf8'), HELP=fs.readFileSync(__dirname+'/helpers.js','utf8');
const P=require('./personas9.js'); const only=process.argv[2];
(async()=>{ const browser=await puppeteer.launch({executablePath:'/usr/bin/google-chrome',args:['--no-sandbox','--disable-gpu'],headless:'new'}); const report=[];
 for(const p of P){ if(only && only.split(',').indexOf(p.id)<0) continue;
  const page=await browser.newPage(); const issues=[]; const notes=[];
  await page.setBypassCSP(true); await page.setViewport({width:p.w,height:p.h||760,deviceScaleFactor:1});
  page.on('pageerror',e=>issues.push('JS ERROR: '+e.message.split('\n')[0])); page.on('console',m=>{ if(m.type()==='error'&&!/manifest|icon-192|favicon/.test(m.text())) issues.push('console: '+m.text().slice(0,160)); }); page.on('dialog',d=>d.accept());
  await page.evaluateOnNewDocument((demo,help,prefs,ls)=>{ try{ if(window.name!=='h5'){ sessionStorage.clear(); window.name='h5'; } }catch(e){}
    if(demo) eval(demo); else { try{ if(!sessionStorage.getItem('h5init')){ localStorage.clear(); sessionStorage.setItem('h5init','1'); } }catch(e){} }
    if(prefs){ const c=JSON.parse(localStorage.getItem('plannerPrefs')||'{}'); localStorage.setItem('plannerPrefs',JSON.stringify(Object.assign(c,prefs))); }
    if(ls) Object.keys(ls).forEach(k=>localStorage.setItem(k,ls[k]));
    document.addEventListener('DOMContentLoaded',()=>eval(help)); }, p.demo?DEMO:'', HELP, p.prefs||null, p.ls||null);
  if(p.native) await page.evaluateOnNewDocument(NATIVE); await page.goto(APP); await new Promise(r=>setTimeout(r,1000));
  let n=0; const H={ page,
    wait:ms=>new Promise(r=>setTimeout(r,ms||250)),
    shot:async name=>{ await new Promise(r=>setTimeout(r,300)); await page.screenshot({path:'out/'+p.id+'_'+String(++n).padStart(2,'0')+'_'+name+'.png'}); },
    step:async (label, fn, ...a)=>{ try{ const r=await page.evaluate(fn, ...a); await new Promise(r=>setTimeout(r,350)); await page.evaluate(l=>window.__T&&window.__T.stack(l), label); return r; }catch(e){ issues.push('STEP FAIL ['+label+']: '+e.message.split('\n')[0]); } },
    expect:(cond,msg)=>{ if(!cond) issues.push('EXPECT: '+msg); },
    note:m=>notes.push(m),
    layout:async where=>{ const r=await page.evaluate(()=>{ const out=[]; const vw=document.documentElement.clientWidth;
        if(document.documentElement.scrollWidth>vw+2) out.push('page scrolls sideways');
        document.querySelectorAll('.ovl.open button, .view.active button, header button, .chip, .tab').forEach(el=>{ const cs=getComputedStyle(el); if(cs.display==='none'||!el.offsetParent) return; const r=el.getBoundingClientRect();
          if(r.right>vw+2||r.left<-2) out.push('off screen: '+(el.id||el.className)+' "'+el.textContent.trim().slice(0,25)+'"');
          if(cs.whiteSpace==='nowrap'&&el.scrollWidth>el.clientWidth+2&&cs.textOverflow!=='ellipsis') out.push('text cut: '+(el.id||el.className)+' "'+el.textContent.trim().slice(0,25)+'"'); });
        return [...new Set(out)].slice(0,10); }); (r||[]).forEach(x=>issues.push('['+where+'] '+x)); } };
  const t0=Date.now(); try{ await p.run(H); }catch(e){ issues.push('RUN FAIL: '+e.message.split('\n')[0]); }
  const tapIssues=await page.evaluate(()=>window.__T?window.__T.issues:['helpers not loaded']).catch(()=>[]);
  report.push({id:p.id, who:p.who, secs:Math.round((Date.now()-t0)/1000), issues:[...new Set([...issues,...tapIssues])], notes});
  await page.close(); }
 await browser.close(); fs.writeFileSync('out/report9'+(only?'_'+only:'')+'.json',JSON.stringify(report,null,1));
 report.forEach(r=>{ console.log('\n## '+r.id+' — '+r.who+' ('+r.secs+'s)'); r.issues.forEach(i=>console.log(' - '+i)); if(!r.issues.length) console.log(' (no issues)'); r.notes.forEach(x=>console.log(' * '+x)); });
})();
