// 20 simulated users: each opens the app with their own settings and does what they would do; we collect errors, layout problems and screenshots
const puppeteer = require('puppeteer-core'); const fs = require('fs');
const BASE = '/tmp/work/shots/base.html', DEMO = fs.readFileSync('/tmp/work/demo/demo-seed.js','utf8');
const P = require('./personas.js');
(async()=>{
  const browser = await puppeteer.launch({ executablePath:'/usr/bin/google-chrome', args:['--no-sandbox','--disable-gpu'], headless:'new' });
  const report = [];
  for(const p of P){
    const page = await browser.newPage(); const issues = [];
    await page.setViewport({ width:p.w||390, height:p.h||800, deviceScaleFactor:1 });
    if(p.reduced) await page.emulateMediaFeatures([{ name:'prefers-reduced-motion', value:'reduce' }]);
    page.on('pageerror', e=>issues.push('JS ERROR: '+e.message));
    page.on('console', m=>{ if(m.type()==='error') issues.push('console: '+m.text()); });
    page.on('dialog', d=>d.accept());
    await page.evaluateOnNewDocument((demo, prefs, extra)=>{
      try{ if(window.name!=='pt'){ localStorage.clear(); sessionStorage.clear(); window.name='pt'; } }catch(e){}
      if(demo){ eval(demo); }
      if(prefs){ const cur = JSON.parse(localStorage.getItem('plannerPrefs')||'{}'); localStorage.setItem('plannerPrefs', JSON.stringify(Object.assign(cur, prefs))); }
      if(extra) Object.keys(extra).forEach(k=>localStorage.setItem(k, extra[k]));
    }, p.demo ? DEMO : '', p.prefs||null, p.ls||null);
    await page.goto('file://'+BASE); await new Promise(r=>setTimeout(r,900));
    let shot = 0;
    const H = {
      wait: ms=>new Promise(r=>setTimeout(r,ms||250)),
      shot: async name=>{ await new Promise(r=>setTimeout(r,450)); await page.screenshot({ path:'out/'+p.id+'_'+(++shot)+'_'+name+'.png' }); },
      js: async (fn, ...a)=>{ try{ return await page.evaluate(fn, ...a); }catch(e){ issues.push('STEP FAIL: '+e.message.split('\n')[0]); } },
      layout: async where=>{ const r = await page.evaluate(()=>{
          const out = []; const vw = document.documentElement.clientWidth;
          if(document.documentElement.scrollWidth > vw+2) out.push('page scrolls sideways ('+document.documentElement.scrollWidth+' > '+vw+')');
          document.querySelectorAll('button, .chip, .tab, .schip, h2, .nowTitle, .gChT, .agtxt, .uttxt').forEach(el=>{
            const cs = getComputedStyle(el); if(cs.display==='none' || !el.offsetParent) return; const r = el.getBoundingClientRect();
            if(r.right > vw+2 || r.left < -2) out.push('off screen: '+(el.id||el.className)+' "'+el.textContent.trim().slice(0,30)+'"');
            if(el.matches('button, .schip, .tab') && cs.whiteSpace==='nowrap' && el.scrollWidth > el.clientWidth+2) out.push('text cut: '+(el.id||el.className)+' "'+el.textContent.trim().slice(0,30)+'"');
          });
          const left = []; const w = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT);
          let n; const L = document.documentElement.lang; if(L!=='fa' && L!=='ar'){ while((n = w.nextNode())){ const e = n.parentElement; if(!e || e.closest('.u,script,style,[data-notr],textarea,td') || !e.offsetParent) continue; if(/[؀-ۿ]/.test(n.nodeValue)) left.push(n.nodeValue.trim().slice(0,50)); } }
          if(left.length) out.push('untranslated: '+[...new Set(left)].slice(0,6).join(' | '));
          return [...new Set(out)].slice(0,12); });
        (r||[]).forEach(x=>issues.push('['+where+'] '+x)); },
    };
    try{ await p.run(H, page); }catch(e){ issues.push('RUN FAIL: '+e.message.split('\n')[0]); }
    report.push({ id:p.id, who:p.who, issues:[...new Set(issues)] });
    await page.close();
  }
  await browser.close();
  fs.writeFileSync('out/report.json', JSON.stringify(report,null,1));
  report.forEach(r=>{ console.log('\n## '+r.id+' — '+r.who); r.issues.forEach(i=>console.log(' - '+i)); if(!r.issues.length) console.log(' (no automatic issues)'); });
})();
