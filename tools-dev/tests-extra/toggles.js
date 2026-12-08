const puppeteer=require('/tmp/work/pt/node_modules/puppeteer-core'); const fs=require('fs');
const APP='file:///tmp/work/planner/app/src/main/assets/index.html';
const DEMO=fs.readFileSync('/tmp/work/demo/demo-seed.js','utf8'), NATIVE=fs.readFileSync('/tmp/work/h5/native_mock.js','utf8');
const W=ms=>new Promise(r=>setTimeout(r,ms)); let fails=0; const ck=(c,m)=>{ console.log((c?'PASS ':'FAIL ')+m); if(!c) fails++; };
async function page(b,feats,extra={}){ const p=await b.newPage(); await p.setViewport({width:390,height:820}); const errs=[]; p.on('pageerror',e=>errs.push(e.message)); p.errs=errs;
  await p.evaluateOnNewDocument((demo,feats,extra)=>{ if(window.name!=='s'){ sessionStorage.clear(); window.name='s'; } eval(demo);
    localStorage.setItem('plannerWelcomeDone','1'); localStorage.setItem('plannerUseDays','6'); localStorage.setItem('plannerFeatures',JSON.stringify(feats)); localStorage.setItem('plannerBusy','{"cap":4}');
    Object.keys(extra).forEach(k=>localStorage.setItem(k,extra[k]));
    const FS=function(){ this.start=function(){}; }; Object.defineProperty(window,'webkitSpeechRecognition',{value:FS,configurable:true,writable:true}); }, DEMO, feats, extra);
  await p.evaluateOnNewDocument(NATIVE); await p.goto(APP); await W(6000); return p; }
(async()=>{ const b=await puppeteer.launch({executablePath:'/usr/bin/google-chrome',args:['--no-sandbox'],headless:'new'});
 // all four off
 let p=await page(b,{rate:0,voice:0,prayer:0,busyWarn:0});
 ck(!(await p.evaluate(()=>document.getElementById('rateOvl').classList.contains('open'))),'rate off: card not shown');
 await p.evaluate(()=>document.querySelector('.tab[data-view=day]').click()); await W(500);
 ck(await p.evaluate(()=>[...document.querySelectorAll('.qaMic')].every(m=>m.style.display==='none')),'voice off: mic hidden');
 ck(!(await p.evaluate(()=>!!document.querySelector('.prayLine'))),'prayer off: no prayer line');
 let busyAny=false; for(let i=0;i<8;i++){ if(await p.evaluate(()=>document.getElementById('dayBusy').innerText.trim())) busyAny=true; await p.evaluate(()=>document.getElementById('dNext').click()); await W(250); }
 ck(!busyAny,'busyWarn off: no busy card over 8 days');
 await p.evaluate(()=>{ document.getElementById('openSettingsBtn').click(); }); await W(400); await p.evaluate(()=>document.querySelector('#accFeatures .accHead').click()); await W(300);
 ck(await p.evaluate(()=>(document.getElementById('prayerOpts').style.display==='none' || feat('sky')) && document.getElementById('busyCapRow').style.display==='none'),'off: city and hours rows hidden in settings');
 // turn on from settings live
 await p.evaluate(()=>{ document.querySelector('#settingsOvl [data-f=prayer]').click(); document.querySelector('#settingsOvl [data-f=busyWarn]').click(); document.querySelector('#settingsOvl [data-f=voice]').click(); }); await W(400);
 ck(await p.evaluate(()=>document.getElementById('prayerOpts').style.display!=='none' && document.getElementById('busyCapRow').style.display!=='none'),'on from settings: rows appear');
 ck(await p.evaluate(()=>!!document.querySelector('.prayLine') && document.getElementById('quickAddInput').closest('.qadd').querySelector('.qaMic').style.display!=='none'),'on from settings: prayer line and mic appear without reload');
 await p.evaluate(()=>{ const s=document.getElementById('prayerCity'); s.value='tabriz'; s.dispatchEvent(new Event('change')); }); await W(300);
 ck(await p.evaluate(()=>document.querySelector('.prayLine').innerText.includes('تبریز') && JSON.parse(localStorage.getItem('plannerPrayer')).city==='tabriz'),'city change saved and shown');
 await p.evaluate(()=>{ const s=document.getElementById('busyCap'); s.value='12'; s.dispatchEvent(new Event('change')); }); await W(200);
 ck(await p.evaluate(()=>JSON.parse(localStorage.getItem('plannerBusy')).cap===12),'busy cap saved');
 ck(p.errs.length===0,'no JS errors (1) '+p.errs.join(';')); await p.close();
 // busy move + undo, and skip
 p=await page(b,{}); await p.evaluate(()=>{ document.getElementById('rateLater').click(); document.querySelector('.tab[data-view=day]').click(); }); await W(400);
 let found=false; for(let i=0;i<10;i++){ if(await p.evaluate(()=>!!document.querySelector('[data-busymove]'))){found=true;break;} await p.evaluate(()=>document.getElementById('dNext').click()); await W(250); }
 ck(found,'busy card with move found');
 if(found){ const before=await p.evaluate(()=>localStorage.getItem('plannerEntries'));
  await p.evaluate(()=>document.querySelector('[data-busymove]').click()); await W(600);
  const mid=await p.evaluate(()=>localStorage.getItem('plannerEntries')); ck(mid!==before,'move changed data');
  const undo=await p.evaluate(()=>{ const u=[...document.querySelectorAll('button')].find(x=>x.offsetParent&&/برگرداندن/.test(x.textContent)); if(u){u.click();return true;} return false; }); await W(800);
  ck(undo,'undo button present'); const after=await p.evaluate(()=>localStorage.getItem('plannerEntries'));
  const norm=s=>{ const o=JSON.parse(s); return JSON.stringify([o.entries,o.untimed]); };
  ck(norm(after)===norm(before),'undo restores entries and untimed exactly');
  await p.evaluate(()=>document.querySelector('[data-busyskip]').click()); await W(200);
  ck(!(await p.evaluate(()=>!!document.querySelector('.busyCard'))),'✕ hides the card'); await p.reload(); await W(3000);
 }
 ck(p.errs.length===0,'no JS errors (2) '+p.errs.join(';')); await p.close();
 // rate flows: never / later / max two asks
 p=await page(b,{}); await p.evaluate(()=>document.getElementById('rateNever').click()); await p.reload(); await W(6000);
 ck(!(await p.evaluate(()=>document.getElementById('rateOvl').classList.contains('open'))),'«دیگر نپرس» stops the card'); await p.close();
 p=await page(b,{},{plannerRate:JSON.stringify({asks:2,state:'later'})});
 ck(!(await p.evaluate(()=>document.getElementById('rateOvl').classList.contains('open'))),'no third ask'); await p.close();
 p=await page(b,{},{plannerRate:JSON.stringify({asks:1,state:'later',week:1,at:Date.now()-5*864e5})});
 ck(!(await p.evaluate(()=>document.getElementById('rateOvl').classList.contains('open'))),'week ask used: no second ask without a full day (3.3.3)'); await p.close();
 p=await page(b,{},{plannerFirstUseAt:String(Date.now()-2*864e5)});
 ck(!(await p.evaluate(()=>document.getElementById('rateOvl').classList.contains('open'))),'not before a week after install (3.3.3)'); await p.close();
 // prayer sanity for all cities, 4 dates
 p=await page(b,{prayer:1}); const cities=await p.evaluate(()=>[...document.getElementById('prayerCity').options].map(o=>o.value));
 ck(cities.length===35,'35 cities in list');
 const bad=[]; for(const c of cities){ await p.evaluate(c=>{ localStorage.setItem('plannerPrayer',JSON.stringify({city:c,show:['fajr','sunrise','dhuhr','sunset','maghrib','isha','midnight']})); },c);
   for(const step of [0,45,100,190]){ await p.evaluate(()=>document.querySelector('.tab[data-view=day]').click());
     const t=await p.evaluate(()=>{ const l=document.querySelector('.prayLine'); return l? [...l.querySelectorAll('b')].map(x=>x.textContent.replace(/[۰-۹]/g,d=>'۰۱۲۳۴۵۶۷۸۹'.indexOf(d))):null; });
     if(!t){ bad.push(c+' none'); break; }
     const m=t.map(s=>{const [h,mm]=s.split(':').map(Number); return h*60+mm;});
     const ok = m[0]<m[1] && m[1]<m[2] && m[2]<m[3] && m[3]<m[4] && m[4]<m[5] && m[0]>=2*60 && m[0]<=6*60+15 && m[2]>=11*60 && m[2]<=13*60 && m[4]>=16*60 && m[4]<=20*60+30;
     if(!ok) bad.push(c+' '+t.join(' '));
     for(let i=0;i<step;i++){} await p.evaluate(n=>{ for(let i=0;i<n;i++) document.getElementById('dNext').click(); }, 45); await W(150); } }
 ck(bad.length===0,'prayer times ordered and in sane ranges for 35 cities × 4 dates '+bad.slice(0,5).join(' | '));
 ck(p.errs.length===0,'no JS errors (3) '+p.errs.join(';')); await p.close();
 console.log('FAILS',fails); await b.close(); })();
