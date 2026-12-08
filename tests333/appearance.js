const puppeteer=require('/tmp/work/pt/node_modules/puppeteer-core'); const fs=require('fs');
const DEMO=fs.readFileSync('/tmp/work/demo/demo-seed.js','utf8');
(async()=>{const b=await puppeteer.launch({executablePath:'/usr/bin/google-chrome',args:['--no-sandbox'],headless:'new'});
 const p=await b.newPage(); await p.setViewport({width:393,height:850}); const errs=[]; p.on('pageerror',e=>errs.push(e.message));
 await p.evaluateOnNewDocument(d=>{ eval(d); localStorage.setItem('plannerOnboarded','1'); localStorage.setItem('plannerPrefs',JSON.stringify({accent:'teal',font:'Vazirmatn',size:'1',days:'pastel',theme:'light',past:'dim',gridStart:6})); },DEMO);
 await p.goto('file:///tmp/work/planner/app/src/main/assets/index.html'); await new Promise(r=>setTimeout(r,1500));
 await p.evaluate(()=>{ document.getElementById('openSettingsBtn').click(); }); await new Promise(r=>setTimeout(r,500));
 await p.evaluate(()=>document.getElementById('openPersonalizeBtn').click()); await new Promise(r=>setTimeout(r,500));
 const ids=['prefLangBox','prefStyleBox','prefThemeBox','prefAccentBox','prefFontBox','prefSizeBox','prefMotionBox','prefSimpleBox','prefDaysBox','prefOdBox','prefRowBox','prefWeekDays'];
 for(const id of ids){
   const r=await p.evaluate(async id=>{ const box=document.getElementById(id); if(!box) return 'missing'; const bs=[...box.querySelectorAll('button')]; if(!bs.length) return 'empty';
     const vis=box.offsetParent?'vis':'hidden'; const t=bs.find(x=>!x.classList.contains('on'))||bs[0]; const before=localStorage.getItem('plannerPrefs');
     const r=t.getBoundingClientRect(); const el=document.elementFromPoint(r.left+r.width/2, r.top+r.height/2);
     if(id==='prefLangBox') return vis+' n='+bs.length+' (skip click)';
     t.click(); await new Promise(r=>setTimeout(r,250)); const after=localStorage.getItem('plannerPrefs');
     return vis+' n='+bs.length+' hitOK='+(el===t||t.contains(el))+' changed='+(before!==after)+' hit='+(el&&(el.id||el.className)); }, id);
   console.log(id, r);
 }
 console.log('errs', errs.join(' | ')); await b.close(); })();
