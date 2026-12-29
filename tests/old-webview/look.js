const {open,sleep}=require('./cdp.js');const [,,app,...vs]=process.argv;
(async()=>{await Promise.all(vs.map(async v=>{for(const [n,lang,theme,w,h] of [['en','en','dark',412,846],['ar','ar','light',360,640],['ru','ru','light',768,1024]]){const b=await open(v,{w,h});
 await b.init(`localStorage.setItem('plannerOnboarded','1');localStorage.setItem('plannerFirstUseAt','1');`);await b.go('file://'+app+'/app/src/main/assets/index.html',1500);
 await b.ev(`localStorage.setItem('plannerPrefs',JSON.stringify({lang:'${lang}',theme:'${theme}',dark:'${theme}'==='dark'?'on':'off'}))`);await b.go('file://'+app+'/app/src/main/assets/index.html',2200);
 await b.ev(`(async()=>{if('${theme}'==='dark')document.body.classList.add('dark');for(let i=1;i<=13;i++){const d=addDays(new Date(),-i);untimed[isoDate(d.getFullYear(),d.getMonth()+1,d.getDate())]=[{id:'q'+i,text:'Task '+i,done:false,priority:0}]}recurring.push({id:'rr',text:'Math',freq:'daily',priority:0,startISO:todayISOStr(),cl:[{id:'a',text:'Algebra'},{id:'b',text:'B'}]});await saveAll()})()`);
 await b.tap('.tab[data-view=report]');await b.tap('#ovSelGo');await b.tap('[data-ovsel="1"]');await b.tap('[data-ovsel="3"]');await b.shot(`/tmp/s/lk1-${n}-${v}.png`);
 const bar=await b.ev("(function(){var r=document.getElementById('ovSelBar').getBoundingClientRect();return Math.round(r.bottom)+'/'+innerHeight+' sw'+document.documentElement.scrollWidth})()");
 await b.tap('[data-ovmv=tomorrow]');await b.shot(`/tmp/s/lk2-${n}-${v}.png`);
 await b.ev("(function(){var d=new Date(),y=d.getFullYear(),m=d.getMonth()+1,a=d.getDate();openTaskActions({kind:'recurring',y:y,mo:m,da:a,g:getRecurringForDay(y,m,a)[0]})})()");await sleep(300);
 await b.tap('#qaChecklist [data-qaed]');await b.tap('#qaChecklist [data-qadel]');await sleep(500);await b.shot(`/tmp/s/lk3-${n}-${v}.png`);await b.tap('#choiceNo');await b.tap('#qaClose');
 await b.ev("openEditFromDay(...dayOf(new Date()),null,false);mInput.value='Hi'");await b.ev('!!plannerBack()');await sleep(500);await b.shot(`/tmp/s/lk4-${n}-${v}.png`);
 console.log(v,n,bar,b.errs);b.close();}}));process.exit()})().catch(e=>{console.log(e);process.exit(1)})
