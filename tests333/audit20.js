// 20 picky testers: layout + reachability audit across phones, sizes, themes, styles and languages
const puppeteer=require('/tmp/work/pt/node_modules/puppeteer-core'); const fs=require('fs');
const APP='file:///tmp/work/planner/app/src/main/assets/index.html', DEMO=fs.readFileSync('/tmp/work/demo/demo-seed.js','utf8');
const ALLF={prayer:1,prayerNotif:1,qaReview:1,tagWeek:1,encBackup:1};
const P=[
 {id:'p01',who:'دانشجو، گوشی کوچک ۳۲۰',w:320,h:640,prefs:{size:1}},
 {id:'p02',who:'مادر شاغل، فونت درشت‌ترین',w:360,h:760,prefs:{size:1.4},demo:1},
 {id:'p03',who:'برنامه‌نویس، تم تیره کلاسیک',w:393,h:850,prefs:{theme:'dark',style:'classic'},demo:1},
 {id:'p04',who:'معلم، شیشه‌ای تیره',w:412,h:915,prefs:{theme:'dark',style:'glass',size:1.12},demo:1},
 {id:'p05',who:'کاربر انگلیسی',w:375,h:812,prefs:{lang:'en'},demo:1},
 {id:'p06',who:'کاربر روسی، فونت بزرگ',w:360,h:780,prefs:{lang:'ru',size:1.25},demo:1},
 {id:'p07',who:'کاربر عربی',w:390,h:844,prefs:{lang:'ar'},demo:1},
 {id:'p08',who:'سالمند، خیلی بزرگ + ساده',w:360,h:720,prefs:{size:1.25,simple:1}},
 {id:'p09',who:'تبلت ۷۶۸',w:768,h:1024,prefs:{},demo:1},
 {id:'p10',who:'تازه‌کار، اولین باز کردن',w:360,h:800,prefs:{},fresh:1},
 {id:'p11',who:'فونت ساحل، کوچک',w:360,h:740,prefs:{font:'Sahel',size:0.9},demo:1},
 {id:'p12',who:'فونت گوشی، بزرگ، رنگ گلی',w:384,h:830,prefs:{font:'system',size:1.12,accent:'rose'},demo:1},
 {id:'p13',who:'قدرتمند: همهٔ امکانات روشن',w:412,h:900,prefs:{},demo:1,feats:ALLF},
 {id:'p14',who:'همه‌چیز خاموش (مینیمال)',w:360,h:780,prefs:{},demo:1,featsOff:1},
 {id:'p15',who:'گوشی ۳۲۰ + فونت بزرگ + تیره',w:320,h:680,prefs:{size:1.12,theme:'dark'},demo:1},
 {id:'p16',who:'انگلیسی، درشت‌ترین، تیره',w:360,h:760,prefs:{lang:'en',size:1.4,theme:'dark'},demo:1},
 {id:'p17',who:'عربی، کلاسیک، بزرگ',w:375,h:740,prefs:{lang:'ar',style:'classic',size:1.12},demo:1},
 {id:'p18',who:'رنگ زغالی، صمیم',w:393,h:852,prefs:{accent:'graphite',font:'Samim'},demo:1},
 {id:'p19',who:'منظره (گوشی افقی)',w:800,h:360,prefs:{},demo:1},
 {id:'p20',who:'نارنجی، شبنم، روسی تیره',w:412,h:870,prefs:{lang:'ru',accent:'orange',font:'Shabnam',theme:'dark'},demo:1},
];
const only=process.argv[2];
const CHECK=function(where, rootSel, lang){
  const out=[]; const root=rootSel?document.querySelector(rootSel):document.body; if(!root) return ['no root '+rootSel];
  const vw=document.documentElement.clientWidth; const R=root.getBoundingClientRect(); const L=rootSel?R.left:0, Rt=rootSel?R.right:vw;
  const vis=el=>{ if(!el.offsetParent && getComputedStyle(el).position!=='fixed') return false; const r=el.getBoundingClientRect(); return r.width>0&&r.height>0; };
  const name=el=>(el.id?'#'+el.id:el.tagName.toLowerCase()+(el.className&&typeof el.className==='string'?'.'+el.className.trim().split(/\s+/).slice(0,2).join('.'):''))+' "'+(el.placeholder||el.textContent||'').trim().replace(/\s+/g,' ').slice(0,28)+'"';
  const scrollAnc=el=>{ for(let a=el.parentElement;a&&a!==root;a=a.parentElement){ const cs=getComputedStyle(a); if(/auto|scroll/.test(cs.overflowX)&&a.scrollWidth>a.clientWidth+2) return true; } return false; };
  const boxed=el=>{ const cs=getComputedStyle(el); return /BUTTON|INPUT|SELECT|TEXTAREA/.test(el.tagName) || parseFloat(cs.borderTopWidth)>0 || (cs.backgroundColor!=='rgba(0, 0, 0, 0)'&&cs.backgroundColor!=='transparent') || cs.backgroundImage!=='none'; };
  if(!rootSel && document.documentElement.scrollWidth>vw+2) out.push('page scrolls sideways');
  const els=[...root.querySelectorAll('button,input,select,textarea,.dateField,.chip,.cdChip,.agitem,.card,label,h2,h3,h4,.fieldLabel,.setNote,small,span,b,div')].filter(vis);
  els.forEach(el=>{ const r=el.getBoundingClientRect(), cs=getComputedStyle(el);
    if(cs.position==='fixed'||cs.position==='absolute') return;
    if((r.right>Rt+1.5||r.left<L-1.5) && !scrollAnc(el) && /BUTTON|INPUT|SELECT|TEXTAREA/.test(el.tagName)) out.push('sticks out of edge: '+name(el)+' ['+Math.round(r.left)+','+Math.round(r.right)+' of '+Math.round(L)+','+Math.round(Rt)+']');
    if(el.children.length===0 && el.textContent.trim() && cs.overflow!=='visible' && cs.overflowX!=='auto' && el.scrollWidth>el.clientWidth+2 && cs.textOverflow!=='ellipsis' && el.tagName!=='SELECT' && el.tagName!=='INPUT' && el.tagName!=='TEXTAREA') out.push('text cut: '+name(el));
    if(el.tagName==='TEXTAREA' && !el.value && el.placeholder){ const n=el.placeholder.split('\n').length, lh=parseFloat(cs.lineHeight)||parseFloat(cs.fontSize)*1.5; const need=n*lh+parseFloat(cs.paddingTop)+parseFloat(cs.paddingBottom); if(need>el.clientHeight+3) out.push('placeholder clipped: '+name(el)+' needs '+Math.round(need)+' has '+el.clientHeight); }
    if(/BUTTON/.test(el.tagName) && cs.whiteSpace==='nowrap' && el.scrollWidth>el.clientWidth+2 && cs.textOverflow!=='ellipsis') out.push('button text cut: '+name(el));
  });
  // siblings touching / overlapping (vertical stacks of boxed controls)
  const parents=new Set(els.map(e=>e.parentElement));
  parents.forEach(p=>{ if(!p) return; const kids=[...p.children].filter(k=>vis(k)&&!/absolute|fixed|sticky/.test(getComputedStyle(k).position));
    for(let i=1;i<kids.length;i++){ const a=kids[i-1], b=kids[i]; if(!boxed(a)||!boxed(b)) continue; const ra=a.getBoundingClientRect(), rb=b.getBoundingClientRect();
      const hov=Math.min(ra.right,rb.right)-Math.max(ra.left,rb.left); if(hov<20) continue; const gap=rb.top-ra.bottom;
      if(rb.top>=ra.top+4 && gap<3) out.push((gap< -1?'overlap':'touching')+' ('+Math.round(gap)+'px): '+name(a)+' / '+name(b)); } });
  // untranslated Persian
  if(lang && lang!=='fa'){ const w=document.createTreeWalker(root,NodeFilter.SHOW_TEXT); let n, bad=[]; while((n=w.nextNode())){ const t=n.textContent.trim(); if(!t||!/[\u0600-\u06FF]{2}/.test(t)) continue; const pe=n.parentElement; if(!pe||!vis(pe)||pe.closest('bdi.u,.u,script,style,[data-noi18n],select,option')) continue; if(/^[\u06F0-\u06F9\s:\/٫،\-–.]+$/.test(t)) continue; if(lang==='ar' && !/[پچژگکی]/.test(t)) continue; bad.push(t.slice(0,30)); } if(bad.length) out.push('untranslated: '+[...new Set(bad)].slice(0,4).join(' | ')); }
  // small type & small tap targets (notes)
  let small=0, tiny=0; els.forEach(el=>{ const cs=getComputedStyle(el); if(el.children.length===0&&el.textContent.trim()&&parseFloat(cs.fontSize)<10.5) small++; if(el.tagName==='BUTTON'){ const r=el.getBoundingClientRect(); if(r.height<26||r.width<26) tiny++; } });
  if(small) out.push('NOTE tiny text x'+small); if(tiny) out.push('NOTE small tap targets x'+tiny);
  return [...new Set(out)].map(x=>'['+where+'] '+x);
};
(async()=>{ const browser=await puppeteer.launch({executablePath:'/usr/bin/google-chrome',args:['--no-sandbox','--disable-gpu'],headless:'new'}); const report=[];
 for(const p of P){ if(only && !only.split(',').includes(p.id)) continue;
  const page=await browser.newPage(); const issues=[]; const errs=[];
  await page.setViewport({width:p.w,height:p.h,deviceScaleFactor:1});
  page.on('pageerror',e=>errs.push('JS ERROR: '+e.message.split('\n')[0]));
  await page.evaluateOnNewDocument((demo,p)=>{ const off=new Date('2026-12-08T10:20:00').getTime()-Date.now(); const D=Date; class FD extends D{ constructor(...a){ if(a.length) super(...a); else super(D.now()+off); } static now(){ return D.now()+off; } } window.Date=FD;
    if(demo) eval(demo); else { try{ if(!sessionStorage.getItem('a20')){ localStorage.clear(); sessionStorage.setItem('a20','1'); } }catch(e){} }
    if(!p.fresh) localStorage.setItem('plannerOnboarded','1');
    const c=JSON.parse(localStorage.getItem('plannerPrefs')||'{}'); localStorage.setItem('plannerPrefs',JSON.stringify(Object.assign(c,p.prefs)));
    if(p.feats){ const f=JSON.parse(localStorage.getItem('plannerFeatures')||'{}'); localStorage.setItem('plannerFeatures',JSON.stringify(Object.assign(f,p.feats))); }
  }, p.demo?DEMO:'', p);
  await page.goto(APP); await new Promise(r=>setTimeout(r,1300));
  const lang=p.prefs.lang||'fa';
  if(p.featsOff) await page.evaluate(()=>{ const f={}; Object.keys(FEAT_DEF).forEach(k=>f[k]=0); localStorage.setItem('plannerFeatures',JSON.stringify(f)); document.dispatchEvent(new Event('featchange')); });
  if(p.fresh){ const r=await page.evaluate(CHECK,'onboarding',null,lang).catch(e=>['ERR '+e.message]); issues.push(...r); await page.evaluate(()=>{ const b=[...document.querySelectorAll('button')].find(x=>/شروع|بزن بریم|رد کردن|بعدی/.test(x.textContent)&&x.offsetParent); if(b) b.click(); localStorage.setItem('plannerOnboarded','1'); document.querySelectorAll('.ovl.open,.onb,.onboard').forEach(o=>o.classList.remove('open')); }); }
  const shot=async n=>page.screenshot({path:'/tmp/work/out/a20/'+p.id+'_'+n+'.png'});
  for(const v of ['day','week','month','year','report']){
    await page.evaluate(v=>{ document.querySelectorAll('.ovl.open').forEach(o=>o.classList.remove('open')); const t=document.querySelector('.tab[data-view="'+v+'"]'); if(t) t.click(); }, v); await new Promise(r=>setTimeout(r,500));
    const reach=await page.evaluate(v=>{ const el=document.querySelector('.view.active'); return el?el.id:''; }, v);
    if(!reach) issues.push('[view '+v+'] tab not reachable');
    issues.push(...await page.evaluate(CHECK,'view '+v,null,lang));
    if(v==='day') await shot('day');
  }
  // every tool in the menu
  const tools=await page.evaluate(()=>{ document.getElementById('toolsToggle').click(); return [...document.querySelectorAll('#toolsMenu button')].filter(b=>b.offsetParent).map(b=>b.id||b.textContent.trim().slice(0,20)); });
  await page.evaluate(()=>document.getElementById('toolsToggle').click());
  for(const t of tools){
    const opened=await page.evaluate(async t=>{ document.querySelectorAll('.ovl.open').forEach(o=>o.classList.remove('open'));
      const m=document.getElementById('toolsMenu'); if(m.style.display==='none') document.getElementById('toolsToggle').click();
      const b=document.getElementById(t)||[...document.querySelectorAll('#toolsMenu button')].find(x=>x.textContent.trim().startsWith(t)); if(!b) return 'missing';
      const v0=document.querySelector('.view.active')?.id; b.click(); await new Promise(r=>setTimeout(r,550));
      const o=[...document.querySelectorAll('.ovl.open')].pop(); if(o) return o.id; const v1=document.querySelector('.view.active')?.id; return v1!==v0 ? 'view:'+v1 : 'nothing'; }, t);
    if(opened==='nothing'||opened==='missing') { issues.push('[tool '+t+'] tap did nothing visible'); continue; }
    if(opened.startsWith('view:')) continue;
    // expand interesting states
    if(opened==='recurOvl') await page.evaluate(()=>{ document.getElementById('recFreqWeekly').click(); const k=[...document.getElementById('recDowRow').children]; k[0].click(); k[3].click(); document.getElementById('recTimeToggle').click(); document.getElementById('recPerDayToggle').click(); document.getElementById('recEndToggle').click(); document.getElementById('recRemHead').click(); });
    if(opened==='cdOvl') await page.evaluate(()=>document.getElementById('cdTimeToggle').click());
    await new Promise(r=>setTimeout(r,250));
    // check the sheet at several scroll positions
    const sh='#'+opened+' .sheet';
    const H=await page.evaluate(s=>{ const e=document.querySelector(s); return e?[e.scrollHeight,e.clientHeight]:[0,0]; }, sh);
    for(let y=0, k=0; y<H[0] && k<12; y+=Math.max(200,H[1]-80), k++){
      await page.evaluate((s,y)=>{ const e=document.querySelector(s); if(e) e.scrollTop=y; }, sh, y); await new Promise(r=>setTimeout(r,120));
      issues.push(...await page.evaluate(CHECK,opened, sh, lang));
      if(k===0 && /recurOvl|goalOvl|cdOvl|settingsOvl/.test(opened)) await shot(opened);
    }
  }
  await page.evaluate(()=>document.querySelectorAll('.ovl.open').forEach(o=>o.classList.remove('open')));
  report.push({id:p.id, who:p.who, tools:tools.length, issues:[...new Set([...errs,...issues])]});
  await page.close(); process.stdout.write(p.id+' ');
 }
 fs.writeFileSync('/tmp/work/out/a20/report.json', JSON.stringify(report,null,1));
 const agg={}; report.forEach(r=>r.issues.forEach(i=>{ const k=i.replace(/\[\d+,\d+ of \d+,\d+\]/,'').replace(/\(-?\d+px\)/,'').replace(/x\d+$/,''); (agg[k]=agg[k]||[]).push(r.id); }));
 console.log('\n');
 Object.entries(agg).sort((a,b)=>b[1].length-a[1].length).forEach(([k,v])=>console.log(v.length+'\t'+k+'\t'+v.slice(0,6).join(',')));
 await browser.close(); })();
