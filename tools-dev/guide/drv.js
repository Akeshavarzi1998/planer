// usage: node drv.js steps.json  -> screenshots in raw/
const puppeteer=require('/tmp/work/pt/node_modules/puppeteer-core');const fs=require('fs');
const steps=JSON.parse(fs.readFileSync(process.argv[2],'utf8'));
const W=+(process.env.W||390), H=+(process.env.H||820), S=+(process.env.S||2);
(async()=>{const b=await puppeteer.launch({executablePath:'/usr/bin/google-chrome',args:['--no-sandbox','--font-render-hinting=none'],headless:'new'});
for(const st of steps){
 const p=await b.newPage();await p.setViewport({width:st.w||W,height:st.h||H,deviceScaleFactor:S});
 await p.emulateTimezone('Asia/Tehran');
 const errs=[];p.on('pageerror',e=>errs.push(e.message));
 await p.evaluateOnNewDocument((seed,at,prefs,extra)=>{
   sessionStorage.clear();
   const R=Date, delta=new R(at).getTime()-R.now();
   class F extends R{constructor(...a){ if(a.length) super(...a); else super(R.now()+delta);} static now(){return R.now()+delta;}}
   window.Date=F;
   eval(seed);
   const c=JSON.parse(localStorage.getItem('plannerPrefs')||'{}'); Object.assign(c,prefs||{}); localStorage.setItem('plannerPrefs',JSON.stringify(c));
   localStorage.setItem('plannerWelcomeDone','1');
   if(extra) eval(extra);
 },fs.readFileSync('/tmp/work/demo/demo-seed.js','utf8'), st.at||'2026-12-05T10:40:00+03:30', st.prefs||{}, st.pre||'');
 await p.goto('file:///tmp/work/planner/app/src/main/assets/index.html');await new Promise(r=>setTimeout(r,1000));
 await p.addStyleTag({content:'#toast{display:none!important}.ovl.open{position:absolute;align-items:flex-start;min-height:100%;animation:none!important}.ovl.open .sheet{max-height:none!important;overflow:visible!important;animation:none!important}.gMark{outline:3px solid #E0533D!important;outline-offset:2px;border-radius:10px}.gNum{position:absolute;z-index:99999;width:24px;height:24px;border-radius:50%;background:#E0533D;color:#fff;font:700 14px Vazirmatn,sans-serif;display:flex;align-items:center;justify-content:center;box-shadow:0 1px 4px rgba(0,0,0,.3);pointer-events:none}'});
 await p.evaluate(()=>{ window.__mark=(sel,n,pos)=>{ const e=typeof sel==='string'?document.querySelector(sel):sel; if(!e) return 'nomark:'+sel; e.classList.add('gMark'); if(n){ const r=e.getBoundingClientRect(); const d=document.createElement('div'); d.className='gNum'; d.textContent=n.toLocaleString('fa-IR'); d.style.top=(r.top+window.scrollY-10)+'px'; d.style.left=(pos==='r'? r.right+window.scrollX-14 : r.left+window.scrollX-10)+'px'; document.body.appendChild(d);} return 'ok'; }; });
 for(const js of (Array.isArray(st.js)?st.js:[st.js||''])){ try{ const r=await p.evaluate(js); if(typeof r==='string'&&r) errs.push('R:'+r); }catch(e){ errs.push('step:'+e.message);} await new Promise(r=>setTimeout(r,st.wait||450)); }
 const OUT=process.env.OUT||'raw', webp=!!process.env.WEBP;
 const out=OUT+'/'+st.name+(webp?'.webp':'.png'); const fmt=webp?{type:'webp',quality:+(process.env.Q||72)}:{};
 if(st.els){ const r=await p.evaluate((els,pad)=>{ let a=1e9,b=1e9,c=-1e9,d=-1e9; for(const s of els){ const e=document.querySelector(s); if(!e) continue; const q=e.getBoundingClientRect(); a=Math.min(a,q.left);b=Math.min(b,q.top+scrollY);c=Math.max(c,q.right);d=Math.max(d,q.bottom+scrollY);} return {x:Math.max(0,a-pad),y:Math.max(0,b-pad),width:Math.min(innerWidth,c+pad)-Math.max(0,a-pad),height:d-b+2*pad}; }, st.els, st.pad==null?8:st.pad);
   await p.screenshot(Object.assign({path:out,clip:r,captureBeyondViewport:true},fmt)); }
 else
 if(st.el){ await p.evaluate(sel=>{ const keep=document.querySelector(sel)?.closest('.ovl'); document.querySelectorAll('.ovl.open').forEach(o=>{ if(o!==keep) o.classList.remove('open'); }); document.activeElement&&document.activeElement.blur&&document.activeElement.blur(); }, st.el); await new Promise(r=>setTimeout(r,200)); const e=await p.$(st.el); try{ if(e) await e.screenshot(Object.assign({path:out},fmt)); else errs.push('no el '+st.el);}catch(x){errs.push('shot:'+x.message);} }
 else await p.screenshot(Object.assign({path:out},fmt));
 if(errs.length) console.log(st.name, errs);
 await p.close();
}
await b.close();})();
