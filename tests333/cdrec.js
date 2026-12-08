const puppeteer=require('/tmp/work/pt/node_modules/puppeteer-core');
const W=ms=>new Promise(r=>setTimeout(r,ms||400)); let fails=0; const ok=(c,m)=>{ console.log((c?'PASS ':'FAIL ')+m); if(!c) fails++; };
(async()=>{const b=await puppeteer.launch({executablePath:'/usr/bin/google-chrome',args:['--no-sandbox'],headless:'new'}); const errs=[];
 const p=await b.newPage(); await p.setViewport({width:380,height:820}); p.on('pageerror',e=>errs.push(e.message));
 await p.evaluateOnNewDocument(()=>{ const off=new Date('2026-12-08T10:20:00').getTime()-Date.now(); const D=Date; class FD extends D{ constructor(...a){ if(a.length) super(...a); else super(D.now()+off); } static now(){ return D.now()+off; } } window.Date=FD; if(!sessionStorage.getItem('i')){ localStorage.clear(); sessionStorage.setItem('i','1'); } localStorage.setItem('plannerOnboarded','1'); });
 await p.goto('file:///tmp/work/planner/app/src/main/assets/index.html'); await W(1500);
 // countdown with time today 13:30
 let r=await p.evaluate(async()=>{ document.getElementById('openCdBtn').click(); await new Promise(r=>setTimeout(r,300));
   document.getElementById('cdText').value='امتحان'; cdPickISO='2026-12-08'; document.getElementById('cdTimeToggle').click();
   document.getElementById('cdHour').value='13'; document.getElementById('cdMin').value='30'; await document.getElementById('cdAdd').onclick();
   document.getElementById('cdText').value='سفر'; cdPickISO='2026-12-20'; await document.getElementById('cdAdd').onclick();
   document.getElementById('cdText').value='گذشته'; cdPickISO='2026-12-08'; document.getElementById('cdTimeToggle').click(); document.getElementById('cdHour').value='8'; await document.getElementById('cdAdd').onclick();
   return { list: countdowns.map(c=>c.text+'|'+(c.t||'')), cl: document.getElementById('cdList').textContent, tog: document.getElementById('cdTimeToggle').textContent }; });
 ok(r.list.join(',')==='امتحان|13:30,سفر|', 'saved with time '+r.list);
 ok(/۳ ساعت و ۱۰ دقیقه/.test(r.cl), 'hours+minutes shown: '+r.cl.slice(0,80));
 ok(/ساعت ۱۳:۳۰/.test(r.cl), 'time shown next to date');
 await p.evaluate(()=>{ document.getElementById('cdOvl').classList.remove('open'); dayCur=new Date(); document.querySelector('.tab[data-view="day"]').click(); }); await W(500);
 r=await p.evaluate(()=>document.getElementById('dayCountdowns').textContent); ok(/۳ ساعت و ۱۰ دقیقه/.test(r) && /سفر/.test(r), 'day page shows countdowns: '+r);
 await p.evaluate(()=>{ setFeat('cdDay',false); }); await W(300);
 r=await p.evaluate(()=>document.getElementById('dayCountdowns').textContent); ok(r==='', 'toggle hides day countdowns');
 await p.evaluate(()=>{ setFeat('cdDay',true); }); await W(200);
 // recurring per day
 r=await p.evaluate(async()=>{ document.getElementById('openRecurBtn').click(); await new Promise(r=>setTimeout(r,300));
   recurInput.value='ورزش'; document.getElementById('recFreqWeekly').click();
   const btns=[...document.getElementById('recDowRow').children]; btns[0].click(); btns[2].click();
   document.getElementById('recTimeToggle').click(); document.getElementById('recHourSel').value='7'; document.getElementById('recMinSel').value='0';
   const tv=getComputedStyle(document.getElementById('recPerDayToggle')).display;
   document.getElementById('recPerDayToggle').click();
   const sels=document.querySelectorAll('#recPerDayBox select'); const n=sels.length;
   const s2=[...sels].filter(x=>x.dataset.pd==='2'); s2.find(x=>x.dataset.pk==='h').value='18'; s2.find(x=>x.dataset.pk==='h').dispatchEvent(new Event('change',{bubbles:true}));
   s2.find(x=>x.dataset.pk==='mins').value='60'; s2.find(x=>x.dataset.pk==='mins').dispatchEvent(new Event('change',{bubbles:true}));
   const mainHidden=getComputedStyle(document.getElementById('recTimeRow')).display;
   await document.getElementById('recurAddBtn').onclick();
   const rule=recurring.find(x=>x.text==='ورزش');
   return { tv, n, mainHidden, dt:JSON.stringify(rule.dt), h:rule.h, list:document.getElementById('recurList').textContent }; });
 ok(r.tv!=='none' && r.n===6 && r.mainHidden==='none', 'per-day UI '+JSON.stringify([r.tv,r.n,r.mainHidden]));
 ok(r.dt==='{"0":{"h":7,"m":0,"mins":15},"2":{"h":18,"m":0,"mins":60}}' && r.h===7, 'rule.dt saved '+r.dt);
 ok(/۱۸:۰۰/.test(r.list), 'list shows per-day times');
 // dow 2 = Monday (Sat=0). 2026-12-14 is Monday? compute
 r=await p.evaluate(()=>{ const out={}; for(let d=12; d<=18; d++){ const it=getRecurringForDay(2026,12,d).find(x=>x.text==='ورزش'); if(it) out[d]=it.h+':'+it.mins; } return out; });
 ok(JSON.stringify(r)==='{"12":"7:15","14":"18:60"}', 'engine per-day '+JSON.stringify(r));
 r=await p.evaluate(()=>{ const id=recurring.find(x=>x.text==='ورزش').id; return auditSched('r|'+id+'|2026-12-14').map(t=>new Date(t).getHours()); }); ok(r[0]===18 && r[1]===19, 'auditSched per-day '+r);
 // edit loads back
 r=await p.evaluate(()=>{ editRecurRule(recurring.find(x=>x.text==='ورزش').id); return [document.getElementById('recPerDayToggle').classList.contains('on'), document.querySelectorAll('#recPerDayBox select').length, [...document.querySelectorAll('#recPerDayBox select')].map(x=>x.value).join(',')]; });
 ok(r[0] && r[1]===6 && r[2]==='7,0,15,18,0,60', 'edit restores '+r);
 // toggle off -> engine uses main time
 r=await p.evaluate(()=>{ setFeat('recDayTime',false); return getRecurringForDay(2026,12,14).find(x=>x.text==='ورزش').h; }); ok(r===7, 'feature off uses one time');
 // English
 await p.evaluate(()=>{ setFeat('recDayTime',true); });
 console.log('errs', errs.join('|')||'none'); if(errs.length) fails++;
 console.log(fails?'FAILURES '+fails:'ALL PASS'); await b.close(); })();
