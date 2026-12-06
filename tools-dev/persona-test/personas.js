// each user: who they are, their settings, and what they do in the app
const tab = v=>`document.querySelector('.tab[data-view=${v}]').click()`;
async function tour(H, opts={}){
  for(const v of ['day','week','month','year','report']){ await H.js(new Function(tab(v))); await H.wait(200); await H.layout(v); if(opts.shots) await H.shot(v); }
  await H.js(()=>document.querySelector('.tab[data-view=day]').click());
}
async function quick(H, text){ await H.js(t=>{ const i = document.getElementById('quickAddInput'); i.value = t; document.getElementById('quickAddBtn').click(); }, text); await H.wait(300); }
async function openTool(H, id){ await H.js(i=>{ document.getElementById('toolsToggle').click(); document.getElementById(i).click(); }, id); await H.wait(300); }
async function closeAll(H){ await H.js(()=>document.querySelectorAll('.ovl.open').forEach(o=>o.classList.remove('open'))); await H.wait(450); }
async function sheets(H, opts={}){
  for(const id of ['openSettingsBtn','openHabitsBtn','openRecurBtn','openPomoBtn','openNotesBtn','openBacklogBtn','openSearchBtn','openBadgesBtn','openCountdownBtn']){
    const ok = await H.js(i=>!!document.getElementById(i), id); if(!ok) continue;
    await openTool(H, id); await H.layout(id); if(opts.shots) await H.shot(id); await closeAll(H);
  }
}
module.exports = [
 { id:'u01', who:'کنکوری ۱۷ ساله، مشاور گزارش می‌خواهد', demo:true, run: async H=>{
   await tour(H); await quick(H,'فردا ساعت ۸ تست زیست ۹۰ دقیقه #مطالعه'); await quick(H,'۲۰:۰۰ مرور شیمی ۴۵ دقیقه !');
   await H.js(()=>{ document.querySelector('.tab[data-view=report]').click(); document.getElementById('rptOpen').click(); });
   await H.layout('report sheet'); await H.shot('rptsheet');
   await H.js(()=>{ document.getElementById('rptMake').click(); }); await H.wait(400); await H.layout('report page'); await H.shot('rptpage'); } },
 { id:'u02', who:'دانشجوی ADHD، حواس‌پرت، فقط ثبت سریع', run: async H=>{
   for(const t of ['ساعت ۹ کلاس','خرید نان','۱۰:۳۰ جلسه','پس فردا دندانپزشکی ساعت ۵ عصر','!! تحویل پروژه']) await quick(H,t);
   await H.shot('day'); await H.js(()=>document.querySelector('#dayGame [data-gch]')?.click()); await H.wait(400); await H.shot('chclick'); await tour(H); } },
 { id:'u03', who:'حسابدار کمال‌گرا، همه‌چیز دقیق، تکراری‌ها', prefs:{ style:'classic' }, run: async H=>{
   await openTool(H,'openRecurBtn'); await H.js(()=>{ document.getElementById('recurInput').value='بستن حساب‌های روزانه'; document.getElementById('recRemHead').click(); document.querySelector('#recRemBtns [data-n="3"]').click(); });
   await H.layout('recur'); await H.shot('recur'); await H.js(()=>document.getElementById('recurAddBtn').click()); await closeAll(H); await tour(H,{shots:false}); await H.shot('classicweek'); } },
 { id:'u04', who:'طراح آزادکار شلوغ، رنگ و برچسب', demo:true, prefs:{ days:'vivid', accent:'rose' }, run: async H=>{ await tour(H,{shots:true}); } },
 { id:'u05', who:'مادر سه فرزند، وقت کم، گوشی کوچک', w:340, h:700, run: async H=>{ await quick(H,'۷:۰۰ صبحانه بچه‌ها'); await quick(H,'۱۶:۰۰ کلاس شنای مریم'); await tour(H); await sheets(H); await H.shot('small'); } },
 { id:'u06', who:'بازنشستهٔ ۶۸ ساله، چشم ضعیف، متن خیلی درشت', prefs:{ size:1.4, rowH:'l' }, run: async H=>{ await quick(H,'۱۰:۰۰ قرص فشار'); await tour(H,{shots:true}); await sheets(H); } },
 { id:'u07', who:'پرستار شیفت شب', prefs:{ gridStart:0, gridEnd:24, theme:'dark' }, run: async H=>{ await quick(H,'۲۲:۰۰ شیفت بیمارستان ۸ ساعت'); await tour(H,{shots:true}); } },
 { id:'u08', who:'بنیان‌گذار استارتاپ، کاربر حرفه‌ای', demo:true, run: async H=>{ await tour(H); await sheets(H); await H.js(()=>{ document.getElementById('openSearchBtn') && (document.getElementById('toolsToggle').click(), document.getElementById('openSearchBtn').click()); }); } },
 { id:'u09', who:'نوجوان ۱۳ ساله گیمر', demo:true, run: async H=>{ await H.js(()=>document.querySelector('.tab[data-view=day]').click()); await H.shot('game'); await H.js(()=>window.showLevelUp && showLevelUp(9)); await H.shot('levelup'); } },
 { id:'u10', who:'مشاور تحصیلی، کد گزارش را بررسی می‌کند', demo:true, run: async H=>{
   await H.js(()=>{ document.querySelector('.tab[data-view=report]').click(); document.getElementById('rptOpen').click(); document.getElementById('rptMake').click(); });
   const code = await H.js(()=>document.querySelector('.rCode b').textContent);
   await H.js(c=>{ document.getElementById('rptPageClose').click(); document.getElementById('rptOpen').click(); document.querySelector('#rptVerifyAcc .accHead').click(); document.getElementById('rptVerifyIn').value=c; document.getElementById('rptVerifyBtn').click(); }, code);
   await H.shot('verify'); await H.layout('verify'); } },
 { id:'u11', who:'آدم مضطرب، از قرمز و فشار بدش می‌آید', demo:true, prefs:{ pastLvl:20 }, run: async H=>{ await tour(H,{shots:true}); } },
 { id:'u12', who:'مینیمالیست، حالت ساده', prefs:{ simple:1 }, run: async H=>{ await quick(H,'۹:۰۰ نوشتن'); await tour(H,{shots:true}); await sheets(H); } },
 { id:'u13', who:'ورزشکار، عادت‌ها', run: async H=>{ await openTool(H,'openHabitsBtn'); await H.js(()=>document.getElementById('habitSugHead').click()); await H.shot('sug');
   await H.js(()=>{ document.querySelectorAll('.hSug').forEach((b,i)=>{ if(i<4) b.click(); }); }); await H.wait(300); await H.js(()=>document.querySelector('[data-hmore]')?.click()); await H.shot('habits'); await H.layout('habits'); } },
 { id:'u14', who:'کاربر مذهبی، تعطیلات و رمضان', run: async H=>{ await H.js(()=>{ document.querySelector('.tab[data-view=month]').click(); document.getElementById('monthSel').value=12; document.getElementById('monthSel').dispatchEvent(new Event('change')); }); await H.shot('esfand'); await tour(H); } },
 { id:'u15', who:'کاربر عرب‌زبان عراقی', demo:true, prefs:{ lang:'ar' }, run: async H=>{ await tour(H,{shots:true}); await sheets(H); await quick(H,'غدا الساعة 9 درس رياضيات 60 دقيقة'); await H.shot('qa'); } },
 { id:'u16', who:'روس مقیم تهران', demo:true, prefs:{ lang:'ru' }, run: async H=>{ await tour(H,{shots:true}); await sheets(H,{shots:true}); await quick(H,'завтра в 10:30 встреча 45 мин'); } },
 { id:'u17', who:'دورکار انگلیسی‌زبان', demo:true, prefs:{ lang:'en' }, run: async H=>{ await tour(H,{shots:true}); await sheets(H,{shots:true});
   await H.js(()=>{ document.querySelector('.tab[data-view=report]').click(); document.getElementById('rptOpen').click(); document.getElementById('rptMake').click(); }); await H.wait(300); await H.layout('en report'); await H.shot('rpt'); } },
 { id:'u18', who:'دیسلکسیک، فونت گوشی و کنتراست', prefs:{ font:'system', size:1.25, theme:'dark' }, demo:true, run: async H=>{ await tour(H,{shots:true}); } },
 { id:'u19', who:'شب‌زنده‌دار اهمال‌کار، سه روز سر نزده', demo:true, reduced:true, run: async H=>{ await H.js(()=>document.querySelector('.tab[data-view=report]').click()); await H.shot('report'); await H.js(()=>document.querySelector('.tab[data-view=day]').click()); await H.shot('day'); } },
 { id:'u20', who:'مدیر چند پروژه، تبلت', w:820, h:1100, demo:true, run: async H=>{ await tour(H,{shots:true}); } },
];
