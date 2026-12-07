const puppeteer=require('/tmp/work/pt/node_modules/puppeteer-core'); const fs=require('fs');
const APP='file:///tmp/work/planner/app/src/main/assets/index.html';
const DEMO=fs.readFileSync('/tmp/work/demo/demo-seed.js','utf8'), NATIVE=fs.readFileSync('/tmp/work/h5/native_mock.js','utf8');
const W=ms=>new Promise(r=>setTimeout(r,ms)); let fails=0; const ck=(c,m)=>{ console.log((c?'PASS ':'FAIL ')+m); if(!c) fails++; };
async function page(b,feats,action,cfg){ const p=await b.newPage(); await p.setViewport({width:390,height:820}); const errs=[]; p.on('pageerror',e=>errs.push(e.message)); p.errs=errs;
  await p.evaluateOnNewDocument((demo,feats,action)=>{ if(window.name!=='s'){ sessionStorage.clear(); window.name='s'; if(action) sessionStorage.setItem('__nextAction',action); } eval(demo);
    localStorage.setItem('plannerWelcomeDone','1'); localStorage.setItem('plannerUseDays','6'); localStorage.setItem('plannerFeatures',JSON.stringify(feats)); localStorage.setItem('plannerRate','{"never":1}');
    window.__speechStarted=0; const FS=function(){ this.start=function(){ window.__speechStarted++; }; }; Object.defineProperty(window,'webkitSpeechRecognition',{value:FS,configurable:true,writable:true}); }, DEMO, feats, action);
  await p.evaluateOnNewDocument(NATIVE);
  await p.evaluateOnNewDocument((cfg)=>{ const c=Object.assign({},cfg); window.__cfg=c; const n=window.PlannerNative; const old=n.sysConfigJson; n.sysConfigJson=function(r){ old.call(n,r); if(r) Object.assign(c,JSON.parse(r)); return JSON.stringify(c); }; }, cfg);
  await p.goto(APP); await W(6000); return p; }
(async()=>{ const b=await puppeteer.launch({executablePath:'/usr/bin/google-chrome',args:['--no-sandbox'],headless:'new'});
 let p=await page(b,{},'',{widgetQuick:true});
 ck(await p.evaluate(()=>window.__cfg.widgetQuick===true),'default on, native stays on');
 await p.evaluate(()=>document.getElementById('openSettingsBtn').click()); await W(400); await p.evaluate(()=>document.querySelector('#accFeatures .accHead').click()); await W(300);
 const t=await p.evaluate(()=>{ const b=document.querySelector('#settingsOvl [data-f=widgetQuick]'); return b && {on:b.classList.contains('on'), vis:!!b.offsetParent, txt:b.textContent}; });
 ck(t && t.on && t.vis,'toggle visible and on in «⚡ ثبت سریع و امکانات»: '+JSON.stringify(t));
 await p.evaluate(()=>document.querySelector('#settingsOvl [data-f=widgetQuick]').click()); await W(300);
 ck(await p.evaluate(()=>window.__cfg.widgetQuick===false && !document.querySelector('#settingsOvl [data-f=widgetQuick]').classList.contains('on')),'turning off sends widgetQuick:false to widgets');
 await p.evaluate(()=>document.querySelector('#settingsOvl [data-f=widgetQuick]').click()); await W(300);
 ck(await p.evaluate(()=>window.__cfg.widgetQuick===true),'turning on again sends true');
 ck(p.errs.length===0,'no JS errors '+p.errs.join(';')); await p.close();
 // native out of step: feature off locally, native on -> synced at start
 p=await page(b,{widgetQuick:0},'',{widgetQuick:true}); ck(await p.evaluate(()=>window.__cfg.widgetQuick===false),'start-up sync fixes native setting'); await p.close();
 // English label
 // widget + action
 p=await page(b,{},'new',{widgetQuick:true});
 ck(await p.evaluate(()=>document.getElementById('quickOvl').classList.contains('open')),'widget «+» opens quick add'); await p.close();
 p=await page(b,{},'voice',{widgetQuick:true}); await W(800);
 ck(await p.evaluate(()=>document.getElementById('quickOvl').classList.contains('open') && (window.__speechStarted>0 || window.__NC.some(c=>c.m==='speechJson'))),'widget mic opens quick add and starts listening');
 ck(p.errs.length===0,'no JS errors '+p.errs.join(';')); await p.close();
 await b.close(); console.log('FAILS',fails); })();
