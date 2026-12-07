const puppeteer=require('/tmp/work/pt/node_modules/puppeteer-core'); const fs=require('fs');
const APP='file:///tmp/work/planner/app/src/main/assets/index.html';
const DEMO=fs.readFileSync('/tmp/work/demo/demo-seed.js','utf8'), NATIVE=fs.readFileSync('/tmp/work/h5/native_mock.js','utf8');
const W=ms=>new Promise(r=>setTimeout(r,ms)); let fails=0; const ck=(c,m)=>{ console.log((c?'PASS ':'FAIL ')+m); if(!c) fails++; };
async function page(b,ls,lang='fa'){ const p=await b.newPage(); await p.setViewport({width:390,height:820}); p.errs=[]; p.on('pageerror',e=>p.errs.push(e.message.split('\n')[0]));
  await p.evaluateOnNewDocument((demo,ls,lang)=>{ if(window.name!=='s'){ sessionStorage.clear(); window.name='s'; } eval(demo);
    localStorage.setItem('plannerWelcomeDone','1'); localStorage.setItem('plannerRate','{"state":"never"}'); localStorage.setItem('plannerPrefs',JSON.stringify({lang}));
    Object.keys(ls).forEach(k=>localStorage.setItem(k,ls[k])); }, DEMO, ls, lang);
  await p.evaluateOnNewDocument(NATIVE); await p.goto(APP); await W(2500); return p; }
const openFeat=async p=>{ await p.evaluate(()=>document.getElementById('openSettingsBtn').click()); await W(400); await p.evaluate(()=>document.querySelector('#accFeatures .accHead').click()); await W(300); };
(async()=>{ const b=await puppeteer.launch({executablePath:'/usr/bin/google-chrome',args:['--no-sandbox'],headless:'new'});
 // A: turn everything on through the settings UI
 let p=await page(b,{plannerNotify:JSON.stringify({enabled:false})});
 await openFeat(p);
 ck(await p.evaluate(()=>document.querySelector('#settingsOvl [data-f=prayerNotif]').style.display==='none'),'prayer off: sub-toggles hidden');
 await p.evaluate(()=>document.querySelector('#settingsOvl [data-f=prayer]').click()); await W(300);
 ck(await p.evaluate(()=>document.querySelector('#settingsOvl [data-f=prayerNotif]').style.display!=='none' && document.getElementById('prayerNotifOpts').style.display==='none'),'prayer on: sub-toggles shown, options closed');
 await p.evaluate(()=>document.querySelector('#settingsOvl [data-f=prayerNotif]').click()); await W(2500);
 ck(await p.evaluate(()=>window.PlannerNotify.getCfg().enabled),'turning on azan notifications enables reminders');
 let pend=await p.evaluate(()=>window.__pendingNotifs().filter(n=>/🕌/.test(n.title)).map(n=>({t:n.title,b:n.body,at:n.schedule.at})));
 ck(pend.length>=39 && pend.length<=42,'azan notifications for 14 days × 3 times: '+pend.length);
 console.log('   sample:', JSON.stringify(pend.slice(0,2)));
 ck(pend.every(n=>new Date(n.at)>new Date()),'all in the future');
 // add 10-min-before
 await p.evaluate(()=>document.querySelector('#prayerNotifOffs [data-po="10"]').click()); await W(2500);
 pend=await p.evaluate(()=>window.__pendingNotifs().filter(n=>/🕌/.test(n.title)).map(n=>n.title));
 ck(pend.some(t=>/۱۰ دقیقه تا/.test(t)) && pend.length>=78,'10-minute-before notifications added: '+pend.length);
 // quiet hours: fajr inside quiet 00:00-07:00 every day
 await p.evaluate(()=>window.PlannerNotify.setCfg({quietOn:true, quiet:Array.from({length:7},()=>({on:true,from:'00:00',to:'07:00'}))})); await W(2500);
 let fajr=await p.evaluate(()=>window.__pendingNotifs().filter(n=>/اذان صبح/.test(n.title)).length);
 ck(fajr>0,'fajr still notified in quiet hours (default) '+fajr);
 await p.evaluate(()=>document.getElementById('prayerNotifQuiet').click()); await W(2500);
 fajr=await p.evaluate(()=>window.__pendingNotifs().filter(n=>/اذان صبح/.test(n.title)).length);
 ck(fajr===0,'fajr dropped when quiet hours respected');
 // auto add
 await p.evaluate(()=>document.querySelector('#settingsOvl [data-f=prayerAdd]').click()); await W(800);
 let rules=await p.evaluate(()=>JSON.parse(localStorage.getItem('plannerEntries')).recurring.filter(r=>r.pt).map(r=>r.pt+':'+r.text+':'+r.mins));
 ck(rules.length===3,'three prayer rules saved (joined by default): '+rules.join(' , '));
 await p.evaluate(()=>{ document.getElementById('settingsOvl').classList.remove('open'); document.querySelector('.tab[data-view=day]').click(); }); await W(600);
 const dayTxt=await p.evaluate(()=>document.getElementById('dayView')? document.getElementById('dayView').innerText : document.body.innerText);
 ck(/نماز ظهر و عصر/.test(dayTxt),'prayer task shows on the day page');
 const times=await p.evaluate(()=>{ const t=new Date(); return [...document.querySelectorAll('*')].filter(e=>e.children.length===0 && /نماز ظهر و عصر/.test(e.textContent)).map(e=>e.closest('[class]').parentElement.innerText.replace(/\s+/g,' ').slice(0,80)); });
 console.log('   rows:', JSON.stringify(times.slice(0,2)));
 // change city → time changes
 const before=await p.evaluate(()=>{ const r=JSON.parse(localStorage.getItem('plannerEntries')); return null; });
 // tick a prayer for today and check overdue excluded tomorrow logic via recurEx
 // B: reload keeps everything and no duplicates
 await p.reload(); await W(2500);
 rules=await p.evaluate(()=>JSON.parse(localStorage.getItem('plannerEntries')).recurring.filter(r=>r.pt).length);
 ck(rules===3,'no duplicate rules after reload');
 // mins change
 await openFeat(p); await p.evaluate(()=>document.querySelector('#prayerAddMins [data-pm="20"]').click()); await W(600);
 ck(await p.evaluate(()=>JSON.parse(localStorage.getItem('plannerEntries')).recurring.filter(r=>r.pt).every(r=>r.mins===20)),'length change applied to all prayers');
 await p.evaluate(()=>document.querySelector('#prayerAddPick [data-pa="fajr"]').click()); await W(600);
 ck(await p.evaluate(()=>JSON.parse(localStorage.getItem('plannerEntries')).recurring.filter(r=>r.pt).length===2),'unpicking fajr removes its rule');
 // turning prayer master off removes rules and notifications
 await p.evaluate(()=>document.querySelector('#settingsOvl [data-f=prayer]').click()); await W(2500);
 ck(await p.evaluate(()=>JSON.parse(localStorage.getItem('plannerEntries')).recurring.filter(r=>r.pt).length===0 && !window.__pendingNotifs().some(n=>/🕌/.test(n.title))),'prayer off: rules and azan notifications gone');
 await p.evaluate(()=>document.querySelector('#settingsOvl [data-f=prayer]').click()); await W(2500);
 ck(await p.evaluate(()=>JSON.parse(localStorage.getItem('plannerEntries')).recurring.filter(r=>r.pt).length===2),'prayer back on: chosen prayers return');
 // together / separately
 await p.evaluate(()=>document.querySelector('#prayerAddPick [data-pa="fajr"]').click()); await W(500);
 await p.evaluate(()=>document.querySelector('#prayerJoinM [data-pj="0"]').click()); await W(600);
 let R=await p.evaluate(()=>JSON.parse(localStorage.getItem('plannerEntries')).recurring.filter(r=>r.pt).map(r=>r.pt+':'+r.text));
 ck(R.length===4 && R.includes('maghrib:🕌 نماز مغرب') && R.includes('isha:🕌 نماز عشا'),'maghrib and isha separately: '+R.join(' , '));
 await p.evaluate(()=>document.querySelector('#prayerJoinZ [data-pz="0"]').click()); await W(600);
 R=await p.evaluate(()=>JSON.parse(localStorage.getItem('plannerEntries')).recurring.filter(r=>r.pt).map(r=>r.pt+':'+r.text));
 ck(R.length===5 && R.includes('dhuhr:🕌 نماز ظهر') && R.includes('asr:🕌 نماز عصر'),'dhuhr and asr separately: '+R.join(' , '));
 await p.evaluate(()=>{ document.querySelector('#prayerJoinZ [data-pz="1"]').click(); }); await W(400); await p.evaluate(()=>document.querySelector('#prayerJoinM [data-pj="1"]').click()); await W(600);
 R=await p.evaluate(()=>JSON.parse(localStorage.getItem('plannerEntries')).recurring.filter(r=>r.pt).map(r=>r.pt+':'+r.text));
 ck(R.length===3 && R.includes('dhuhr:🕌 نماز ظهر و عصر') && R.includes('maghrib:🕌 نماز مغرب و عشا'),'back together: '+R.join(' , '));
 ck(p.errs.length===0,'no JS errors A '+p.errs.join(';')); await p.close();
 // C: rule time follows city and day; overdue excludes prayers
 p=await page(b,{plannerFeatures:JSON.stringify({prayer:1,prayerAdd:1}),plannerPrayer:JSON.stringify({city:'tehran',mJoin:false,zJoin:false})});
 const r1=await p.evaluate(()=>{ const out={}; for(const c of ['tehran','mashhad','tabriz']){ const P=JSON.parse(localStorage.getItem('plannerPrayer')); P.city=c; localStorage.setItem('plannerPrayer',JSON.stringify(P));
   const it=getRecurringForDay(2026,12,8).find(x=>x.pt==='dhuhr'); const t=prayerTimes(new Date(2026,11,8),...PT_CITIES.find(x=>x[0]===c).slice(2,4),3.5).dhuhr; out[c]=[it.h+':'+it.m, Math.floor(t/60)+':'+t%60]; } return out; });
 console.log('   dhuhr rule vs exact:', JSON.stringify(r1));
 ck(r1.tehran[0]!==r1.mashhad[0] && r1.mashhad[0]!==r1.tabriz[0],'rule time follows the city');
 ck(Object.values(r1).every(([a,b2])=>{ const [h,m]=a.split(':').map(Number), [H,M]=b2.split(':').map(Number); const d=(h*60+m)-(H*60+M); return d>=0 && d<5 && m%5===0; }),'rule time is the call rounded up to 5 min');
 ck(await p.evaluate(()=>!getRecurringOverdue().some(x=>/^pt-/.test(x.id))),'prayers never listed as overdue');
 ck(await p.evaluate(()=>{ const g=groupDayEntries(2026,12,8).filter(x=>x.isRecurring && /نماز/.test(x.text)); return g.length===5; }),'grouped into the day timeline (5, all separate)');
 ck(await p.evaluate(()=>{ const c=PT_CITIES.find(x=>x[0]===JSON.parse(localStorage.getItem('plannerPrayer')).city); const t=prayerTimes(new Date(2026,11,8),c[2],c[3],3.5); return t.dhuhr<t.asr && t.asr<t.sunset && t.asr-t.dhuhr>120 && t.asr-t.dhuhr<240; }),'asr between noon and sunset, 2 to 4 h after noon in December');
 ck(await p.evaluate(()=>{ const it=getRecurringForDay(2026,12,8).find(x=>x.pt==='isha'); const m=getRecurringForDay(2026,12,8).find(x=>x.pt==='maghrib'); const c=PT_CITIES.find(x=>x[0]===JSON.parse(localStorage.getItem('plannerPrayer')).city); const t=prayerTimes(new Date(2026,11,8),c[2],c[3],3.5); return it.h*60+it.m>=t.isha && it.h*60+it.m<t.isha+5 && m.h*60+m.m>=t.maghrib && m.h*60+m.m<t.maghrib+5 && /نماز عشا/.test(it.text) && /^🕌 نماز مغرب$/.test(m.text); }),'isha is its own task at isha time, maghrib alone at maghrib');
 // ticking
 const ok=await p.evaluate(async()=>{ const g=groupDayEntries(...todayISOStr().split('-').map(Number)).find(x=>/نماز ظهر/.test(x.text)); recurEx[g.exKey]={done:true}; await saveAll(); return groupDayEntries(...todayISOStr().split('-').map(Number)).find(x=>/نماز ظهر/.test(x.text)).done; });
 ck(ok,'a prayer can be ticked');
 ck(p.errs.length===0,'no JS errors C '+p.errs.join(';')); await p.close();
 // D: English
 p=await page(b,{plannerFeatures:JSON.stringify({prayer:1,prayerNotif:1,prayerAdd:1}),plannerNotify:JSON.stringify({enabled:true})},'en'); await W(2000);
 const en=await p.evaluate(()=>({ rules:JSON.parse(localStorage.getItem('plannerEntries')).recurring.filter(r=>r.pt).map(r=>r.text), n:window.__pendingNotifs().filter(n=>/🕌/.test(n.title)).slice(0,2).map(n=>n.title+' | '+n.body) }));
 console.log('   en:', JSON.stringify(en));
 ck(en.rules.every(t=>!/[؀-ۿ]/.test(t)) && en.n.length && en.n.every(t=>!/[؀-ۿ]/.test(t)),'English texts for prayer tasks and notifications');
 await openFeat(p); const st=await p.evaluate(()=>document.getElementById('prayerNotifOpts').innerText+' '+document.getElementById('prayerAddOpts').innerText);
 ck(!/[؀-ۿ]/.test(st),'English settings fully translated: '+st.replace(/\s+/g,' ').slice(0,200));
 ck(p.errs.length===0,'no JS errors D '+p.errs.join(';')); await p.close();
 p=await page(b,{plannerFeatures:JSON.stringify({prayer:1,prayerAdd:1})},'ar'); await W(1500);
 const ar=await p.evaluate(()=>JSON.parse(localStorage.getItem('plannerEntries')).recurring.filter(r=>r.pt).map(r=>r.text)); console.log('   ar:',JSON.stringify(ar));
 ck(ar.length===3 && ar.includes('🕌 صلاتا المغرب والعشاء'),'Arabic: joined labels');
 await p.close();
 console.log('FAILS',fails); await b.close(); })();

