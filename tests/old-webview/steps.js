module.exports=async(b,S,log,sleep)=>{
 const cnt="document.querySelectorAll('#dayList .agitem,#dayUntimedWrap .utitem').length";
 await b.tap('.tab[data-view=day]');
 const c0=await b.ev(cnt);
 await b.ev("var q=document.getElementById('quickAddInput');q.value='۲۲:۳۰ جلسه آزمایشی ۳۰ دقیقه';q.dispatchEvent(new Event('input',{bubbles:true}))");
 await b.tap('#quickAddBtn');await sleep(500);await S('qarev');
 const save=await b.ev("(function(){var o=document.querySelector('#qaRevOvl.open');if(!o)return '';var x=o.querySelector('.btn.save');return x&&x.id?'#'+x.id:'#qaRevOvl .btn.save'})()"); if(save) await b.tap(save); await sleep(500);
 log.push('quickAdd '+c0+'->'+await b.ev(cnt));
 await b.tap('#dAdd');await sleep(400);await S('modal');log.push('modal:'+await b.ev("(document.querySelector('.ovl.open')||{}).id"));
 await b.ev("var i=document.querySelector('.ovl.open textarea, .ovl.open input[type=text]');i.value='کار دستی';i.dispatchEvent(new Event('input',{bubbles:true}))");
 await b.tap('#mSave');await sleep(600);log.push('manual->'+await b.ev(cnt)+' open:'+await b.ev("(document.querySelector('.ovl.open')||{}).id"));
 await b.ev("[].forEach.call(document.querySelectorAll('.ovl.open'),function(o){o.classList.remove('open')})");
 await S('day2');
 await b.tap('#toolsToggle');await S('tools');await b.tap('#openSettingsBtn');await sleep(500);await S('settings');
 log.push('settings:'+await b.ev("(document.querySelector('.ovl.open')||{}).id"));
 await b.ev("[].forEach.call(document.querySelectorAll('.ovl.open'),function(o){o.classList.remove('open')})");
 for(const id of ['openHabitsBtn','openGoalsBtn','openBadgesBtn','openSearchBtn','openCdBtn','openPomoBtn','openRecurBtn','openEveningBtn']){ const r=await b.ev(`(function(){document.getElementById('${id}').click();return 1})()`);await sleep(300);const o=await b.ev("(document.querySelector('.ovl.open')||{}).id");log.push(id+':'+o);await S(id);await b.ev("[].forEach.call(document.querySelectorAll('.ovl.open'),function(o){o.classList.remove('open')})");}
 if(!process.env.SEED){ await b.S('Page.reload');await sleep(2500);await b.tap('.tab[data-view=day]');log.push('afterReload->'+await b.ev(cnt)); }
};
