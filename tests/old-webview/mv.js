const {open,sleep}=require('./cdp.js');const [,,app,...vs]=process.argv;
(async()=>{await Promise.all(vs.map(async v=>{const b=await open(v,{w:412,h:846});await b.init(`localStorage.setItem('plannerOnboarded','1');localStorage.setItem('plannerFirstUseAt','1')`);
 await b.go('file://'+app+'/app/src/main/assets/index.html',2200);const J=e=>b.ev(e),R=[];const T=(n,g,w)=>R.push((g===w?'ok ':'FAIL ')+n+(g===w?'':' got '+g+' want '+w));
 await J(`(async()=>{const d=addDays(new Date(),-1),y=d.getFullYear(),m=d.getMonth()+1,a=d.getDate();window.Y=[y,m,a];rangeKeys(y,m,a,14,45,60).forEach(k=>entries[k]=timedEntry('حساب کتاب',false,1,'','کار',{n:1}));checklists['t|'+dtKey(y,m,a,14,45)]=[{id:'c1',text:'x',done:false}];
  untimed[untimedKey(y,m,a)]=[{id:'u1',text:'زنگ',done:false,priority:2,tag:'خانه'},{id:'u2',text:'کارت',done:false,priority:1,tag:'کار'}];checklists['u|u1']=[{id:'c2',text:'y',done:true}];checklists['u|u2']=[{id:'c3',text:'z',done:false}];
  const t=addDays(new Date(),1);window.TM=[t.getFullYear(),t.getMonth()+1,t.getDate()];rangeKeys(...TM,9,0,30).forEach(k=>entries[k]=timedEntry('پر',false,0));await saveAll();})()`);
 await b.tap('.tab[data-view=report]');await b.ev("document.querySelector('.ovdItem').scrollIntoView()");await b.shot('/tmp/s/mv-rep-'+v+'.png');
 T('three buttons',await J("document.querySelectorAll('[data-ovact=when]').length"),3);
 const idx=t=>J(`[...document.querySelectorAll('.ovdItem')].find(x=>x.textContent.includes('${t}')).dataset.ovidx`);
 // timed -> tomorrow 9:00 busy, then 10:15
 await b.tap(`[data-ovact=when][data-ovidx="${await idx('حساب')}"]`);T('sheet',await J("schedOvl.classList.contains('open')+' '+schedHour.value+':'+schedMin.value+' '+schedDurVal"),'true 14:45 60');await b.shot('/tmp/s/mv-sheet-'+v+'.png');
 await J("schedY=Y[0];schedMo=Y[1];schedDa=Y[2]");await b.tap('#schedSave');T('past refused',await J("schedOvl.classList.contains('open')"),true);
 await J("schedY=TM[0];schedMo=TM[1];schedDa=TM[2];schedHour.value=9;schedMin.value=0");await b.tap('#schedSave');T('busy refused',await J("schedOvl.classList.contains('open')+' '+entries[dtKey(...TM,9,0)].text"),'true پر');
 await J("schedHour.value=10;schedMin.value=15");await b.tap('#schedSave');
 T('timed moved whole',await J("(function(){var e=entries[dtKey(...TM,10,15)],k='t|'+dtKey(...TM,10,15);return [e.text,e.priority,e.tag,JSON.stringify(e.rem),checklists[k].length,rangeKeys(...TM,10,15,60).every(x=>entries[x]),!!entries[dtKey(...Y,14,45)]].join()})()"),'حساب کتاب,1,کار,{"n":1},1,true,false');
 // undo
 await b.tap('.undoBtn');await sleep(500);T('undo',await J("!!entries[dtKey(...Y,14,45)]+','+!!entries[dtKey(...TM,10,15)]"),'true,false');
 // untimed -> tomorrow with a time
 await b.tap(`[data-ovact=when][data-ovidx="${await idx('زنگ')}"]`);T('untimed default',await J('schedIsUntimed'),true);
 await b.tap('#schedUntimedToggle');await J("schedY=TM[0];schedMo=TM[1];schedDa=TM[2];schedHour.value=18;schedMin.value=0");await b.tap('#schedSave');
 T('untimed->timed',await J("(function(){var e=entries[dtKey(...TM,18,0)];return [e.text,e.priority,e.tag,checklists['t|'+dtKey(...TM,18,0)].length,!!checklists['u|u1']].join()})()"),'زنگ,2,خانه,1,false');
 // to today keeps everything (it used to drop tag, priority, checklist)
 await b.tap(`[data-ovact=today][data-ovidx="${await idx('کارت')}"]`);T('today keeps details',await J("(function(){var n=new Date(),x=(untimed[untimedKey(n.getFullYear(),n.getMonth()+1,n.getDate())]||[])[0];return [x.text,x.priority,x.tag,checklists['u|'+x.id].length].join()})()"),'کارت,1,کار,1');
 // task sheet of a past task
 await J("(function(){var g=findGroupAt(...Y,14,45);openTaskActions({kind:'timed',y:Y[0],mo:Y[1],da:Y[2],g:g})})()");await sleep(300);await b.shot('/tmp/s/mv-qa-'+v+'.png');await b.tap('[data-fix=when]');T('from task sheet',await J("schedOvl.classList.contains('open')&&!!schedMove"),true);await b.tap('#schedCancel');
 // backlog path unchanged
 await J("backlog.push({id:'b1',text:'بی‌تاریخ'});openScheduleFromBacklog(backlog[0])");T('backlog title',await J("document.getElementById('schedTitle').textContent+(schedMove===null)"),'زمان‌بندی کارtrue');await J("schedY=TM[0];schedMo=TM[1];schedDa=TM[2];schedHour.value=20;schedMin.value=0");await b.tap('#schedSave');T('backlog placed',await J("entries[dtKey(...TM,20,0)].text+backlog.length"),'بی‌تاریخ0');
 console.log(v,R.join('\n   '),b.errs);b.close();}));process.exit()})().catch(e=>{console.log(e);process.exit(1)})
