const {open,sleep}=require('./cdp.js');const [,,app,...vs]=process.argv;
(async()=>{await Promise.all(vs.map(async v=>{const b=await open(v,{w:412,h:846});await b.init(`if(!localStorage.getItem('plannerOnboarded'))localStorage.setItem('plannerOnboarded','1');localStorage.setItem('plannerFirstUseAt','1');`);
 await b.go('file://'+app+'/app/src/main/assets/index.html',2200);const J=e=>b.ev(e),R=[];const T=(n,g,w)=>R.push((g===w?'ok ':'FAIL ')+n+(g===w?'':' got '+g+' want '+w));
 const S=async n=>{await b.shot('/tmp/s/id-'+n+'-'+v+'.png')},back=async()=>{await J('!!plannerBack()');await sleep(400)},op=()=>J("[].map.call(document.querySelectorAll('.ovl.open'),function(x){return x.id}).sort().join('+')");
 await J(`(async()=>{window.D=n=>{const d=addDays(new Date(),n);return [d.getFullYear(),d.getMonth()+1,d.getDate()]};window.I=n=>isoDate(...D(n));
  recurring.push({id:'rr',text:'حلی',freq:'daily',priority:3,tag:'درس',color:'',startISO:I(-3),cl:[{id:'a',text:'لوو'},{id:'b',text:'لاند'},{id:'c',text:'سه'}]});
  recurring.push({id:'rt',text:'ورزش',freq:'daily',priority:1,h:8,m:0,mins:30,startISO:I(-1)});
  checklists['r|rr|'+I(-2)]=[{id:'a',text:'لوو',done:true},{id:'b',text:'لاند',done:false}];checklists['r|rr|'+I(1)]=[{id:'a',text:'لوو',done:false},{id:'x',text:'ویژه',done:false}];await saveAll();refreshVisibleViews();})()`);
 // 1 subtask delete
 const occ=n=>J("(clGet('r|rr|'+I("+n+"))||[]).map(x=>x.text).join('،')");
 await J("openTaskActions({kind:'recurring',y:D(0)[0],mo:D(0)[1],da:D(0)[2],g:getRecurringForDay(...D(0)).find(x=>x.id==='rr')})");await sleep(300);
 const del=async t=>{await J(`(function(){var r=[...document.querySelectorAll('#qaChecklist .clRow')].find(x=>x.textContent.includes('${t}'));r.querySelector('[data-qaed]').click()})()`);await sleep(300);await b.tap('#qaChecklist [data-qadel]');};
 await del('سه');T('asks',await op(),'choiceOvl+qaOvl');await S('del');await back();T('back keeps it',await op()+await occ(0),'qaOvlلوو،لاند،سه');
 await del('سه');await b.tap('#choiceA');T('only today',await occ(0)+'|'+await occ(2),'لوو،لاند|لوو،لاند،سه');
 await del('لوو');await b.tap('#choiceB');T('all days',[await occ(0),await occ(1),await occ(2),await occ(-2)].join('|'),'لاند|ویژه|لاند،سه|لوو،لاند');
 await b.tap('.undoBtn');T('all days undo',[await occ(0),await occ(1),await occ(2),await J("document.querySelectorAll('#qaChecklist .clRow').length")].join('|'),'لوو،لاند|لوو،ویژه|لوو،لاند،سه|2');
 await J("document.getElementById('qaClNew').value='تازه'");await b.tap('#qaChecklist [data-qaadd]');await del('تازه');T('own item: no question',await op()+await occ(0),'qaOvlلوو،لاند');
 for(const t of ['لوو','لاند','سه']){ if(!(await occ(0)).includes(t)) {await J("clEnsure('r|rr|'+I(0)).push({id:'c',text:'سه',done:false});qaRenderCL()");} await del(t);await b.tap('#choiceB'); }
 T('emptied everywhere',[await occ(0),await occ(1),await occ(2),await J("'cl' in recurring[0]")].join('|'),'|ویژه||false');
 await J("recurring[0].cl=[{id:'a',text:'لوو'}];setFeat('clDelAsk',0);delete checklists['r|rr|'+I(0)];qaRenderCL()");await del('لوو');T('setting off',await op()+await occ(0)+await occ(2),'qaOvlلوو');await J("setFeat('clDelAsk',1)");await sleep(6500);await b.tap('#qaClose');
 // 2 unsaved text
 const f=()=>J("groupDayEntries(...D(0)).filter(g=>!g.isRecurring).map(g=>g.text).join()");
 const nw=async t=>{await J("openEditFromDay(...D(0),null,false)");await sleep(300);if(t!=null)await J("mInput.value="+JSON.stringify(t))};
 await nw(null);await back();T('empty: closes',await op(),'');
 await nw('خرید');await back();T('asks',await op(),'choiceOvl+ovl');await S('save');await back();T('back again = keep writing',await op()+await J('mInput.value'),'ovlخرید');
 await b.tap('#ovl .sheetX');T('x asks',await op(),'choiceOvl+ovl');await b.tap('#choiceNo');T('keep',await op(),'ovl');
 await J("ovl.click()");await sleep(300);T('outside asks',await op(),'choiceOvl+ovl');await b.tap('#choiceB');T('discard',await op()+await f(),'');
 await nw('خرید۲');await J("document.getElementById('clInput').value='نان'");await back();await b.tap('#choiceA');T('save',await op()+await f()+await J("Object.keys(checklists).some(k=>k[0]==='t'&&checklists[k][0].text==='نان')"),'خرید۲true');
 await J("(function(){var g=groupDayEntries(...D(0)).find(x=>x.text==='خرید۲');openEditFromDay(...D(0),{text:g.text,done:g.done,h:g.h,m:g.m,mins:g.mins,keys:g.keys,priority:g.priority,color:g.color,tag:g.tag},false)})()");await sleep(300);await back();T('unchanged: closes',await op(),'');
 await nw('الف');await b.tap('#mCancel');T('cancel button is direct',await op(),'');await nw('ب');await J('hourSel.value=20');await b.tap('#mSave');T('save button no question',await op(),'');
 await J("openEditUntimed(...D(0),null,false)");await sleep(200);await back();T('untimed empty',await op(),'');
 await J("openRecurSheet()");await sleep(200);await back();T('recurring empty',await op(),'');
 await J("openRecurSheet();recurInput.value='داروها'");await back();T('recurring asks',await op(),'choiceOvl+recurOvl');await b.tap('#choiceA');T('recurring saved',await op()+await J("recurring.some(r=>r.text==='داروها')"),'true');
 await J("recurring=recurring.filter(r=>r.text!=='داروها');openRecurFor({id:'rr'})");await sleep(200);await back();T('rule unchanged',await op(),'');
 await J("openRecurFor({id:'rr'});recurInput.value='حلی۲'");await back();await b.tap('#choiceB');T('rule discard',await op()+await J("recurring[0].text+recurInput.value"),'حلی');
 await J("openRecurFor({id:'rr'});recurInput.value=''");await back();T('emptied: no save choice',await op()+await J("document.getElementById('choiceA').style.display"),'choiceOvl+recurOvlnone');await b.tap('#choiceB');
 await J("setFeat('editAsk',0)");await nw('پ');await back();T('setting off',await op(),'');await J("setFeat('editAsk',1)");
 // 3 recurring occurrence to a chosen time
 await J(`(async()=>{checklists['r|rr|'+I(-2)]=[{id:'a',text:'لوو',done:true},{id:'b',text:'لاند',done:false}];recurring[0].cl=[{id:'a',text:'لوو'}];rangeKeys(...D(1),8,0,30).forEach(k=>entries[k]=timedEntry('پر',false,0));
   untimed[I(-1)]=[{id:'u1',text:'زنگ',done:false,priority:2,tag:'خانه'}];rangeKeys(...D(-1),14,0,60).forEach(k=>entries[k]=timedEntry('حساب',false,1,'','کار'));await saveAll();})()`);
 await b.tap('.tab[data-view=report]');
 const idx=t=>J(`[...document.querySelectorAll('.ovdItem')].find(x=>x.textContent.includes('${t}')).querySelector('[data-ovact=when]').dataset.ovidx`);
 await b.tap(`[data-ovact=when][data-ovidx="${await idx('ورزش')}"]`);T('timed defaults',await J("schedHour.value+':'+schedMin.value+' '+schedDurVal"),'8:0 30');
 await J("schedY=D(1)[0];schedMo=D(1)[1];schedDa=D(1)[2]");await b.tap('#schedSave');T('busy refused',await op(),'schedOvl');await J('schedHour.value=16');await b.tap('#schedSave');
 T('moved',await J("[entries[dtKey(...D(1),16,0)].text,entries[dtKey(...D(1),16,0)].priority,rangeKeys(...D(1),16,0,30).every(k=>entries[k]),getRecurringForDay(...D(-1)).some(x=>x.id==='rt'),getRecurringForDay(...D(1)).some(x=>x.id==='rt')].join()"),'ورزش,1,true,false,true');
 await b.tap('.undoBtn');T('undo',await J("[!!entries[dtKey(...D(1),16,0)],getRecurringForDay(...D(-1)).some(x=>x.id==='rt')].join()"),'false,true');
 const day2=await J("getOverdueItems().findIndex(x=>x.id==='rr'&&x.iso===I(-2))");await b.tap(`[data-ovact=when][data-ovidx="${day2}"]`);await J("schedY=D(2)[0];schedMo=D(2)[1];schedDa=D(2)[2]");await b.tap('#schedSave');
 T('untimed with checklist',await J("(function(){var x=untimed[I(2)][0];return [x.text,x.priority,x.tag,checklists['u|'+x.id].map(y=>y.done).join('/'),!!checklists['r|rr|'+I(-2)]].join()})()"),'حلی,3,درس,true/false,false');
 await J("(function(){var g=groupDayEntries(...D(-1)).find(x=>x.ruleId==='rt');openTaskActions({kind:'recurring',y:D(-1)[0],mo:D(-1)[1],da:D(-1)[2],g:g})})()");await sleep(300);await S('qarec');
 T('sheet offers move',await J("document.querySelectorAll('#qaFix [data-fix]').length>=3"),true);await b.tap('[data-fix=tomorrow]');T('tomorrow: next free',await J("entries[dtKey(...D(1),8,30)].text"),'ورزش');await b.tap('.undoBtn');
 // 4 several together
 await b.tap('.tab[data-view=report]');await b.tap('#ovSelGo');T('buttons off until chosen',await J("[...document.querySelectorAll('[data-ovmv]')].every(b=>b.disabled)"),true);
 const pick=async t=>{const i=await J(`[...document.querySelectorAll('[data-ovsel]')].find(x=>x.textContent.includes('${t}')).dataset.ovsel`);await b.tap(`[data-ovsel="${i}"]`)};
 await pick('زنگ');await pick('حساب');await pick('ورزش');T('count',await J("document.getElementById('ovSelN').textContent"),'۳ کار انتخاب شد');await S('sel');
 await b.tap('[data-ovmv=tomorrow]');T('moved together',await J("[(untimed[I(1)]||[]).map(x=>x.text+x.tag).join(),entries[dtKey(...D(1),14,0)].text+entries[dtKey(...D(1),14,0)].tag,entries[dtKey(...D(1),8,30)].text,getOverdueItems().map(x=>x.text).join('/'),document.getElementById('toast').textContent].join('|')"),'زنگخانه|حسابکار|ورزش|حلی/حلی|۳ کار به فردا منتقل شد برگرداندن');
 await S('moved');await b.tap('.undoBtn');T('one undo for all',await J("getOverdueItems().length"),5);
 await b.tap('#ovSelGo');await b.tap('#ovSelAll');T('all',await J("ovSel.size"),5);await back();T('back leaves choosing',await J("ovSel===null&&!!document.getElementById('ovSelGo')&&document.getElementById('viewReport').classList.contains('active')"),true);
 await b.tap('#ovSelGo');await b.tap('#ovSelAll');await b.tap('[data-ovmv=day]');T('date picker',await op()!=='',true);await J("document.querySelector('.ovl.open .sheetX')&&document.querySelector('.ovl.open .sheetX').click()");await sleep(300);T('picker closed keeps choice',await J("ovSel.size"),5);
 await b.tap('[data-ovmv=today]');T('to today',await J("getOverdueItems().length+'/'+ (untimed[I(0)]||[]).length+'/'+groupDayEntries(...D(0)).filter(g=>/حساب|ورزش/.test(g.text)&&!g.isRecurring).length"),R._t||(await J("(function(){var u=(untimed[I(0)]||[]).length,t=groupDayEntries(...D(0)).filter(g=>/حساب|ورزش/.test(g.text)&&!g.isRecurring).length;return '0/'+u+'/'+t+((u+t)===5?'':' LOST')})()")));
 await b.S('Page.reload');await sleep(2200);T('persisted',await J("getOverdueItems().length"),0);
 console.log(v,R.filter(x=>x[0]==='o').length+' ok',R.filter(x=>x[0]!=='o').join('\n   '),b.errs);b.close();}));process.exit()})().catch(e=>{console.log(e);process.exit(1)})
