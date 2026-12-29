const {open,sleep}=require('./cdp.js');const [,,app,...vs]=process.argv;
(async()=>{let bad=0;await Promise.all(vs.map(async v=>{const b=await open(v,{w:412,h:846});
 // a daily rule with two subtasks, starting yesterday (stored format of the app)
 await b.init(`if(!localStorage.getItem('plannerOnboarded')){localStorage.setItem('plannerOnboarded','1');localStorage.setItem('plannerFirstUseAt','1');}`);
 const url='file://'+app+'/app/src/main/assets/index.html';await b.go(url,2200);
 const out=[];const J=async e=>b.ev(e);
 out.push(await J(`(async()=>{const d=new Date(Date.now()-864e5);const iso=isoDate(d.getFullYear(),d.getMonth()+1,d.getDate());recurring.push({id:'rr1',text:'حلی ۲',freq:'daily',priority:0,startISO:iso,cl:[{id:'a',text:'لوو'},{id:'b',text:'لاند'}]});await saveAll();return recurring.length})()`));
 await b.tap('.tab[data-view=day]');
 const openIt=async()=>{await J(`(function(){const t=[...document.querySelectorAll('#dayList .agtxt,#dayUntimedWrap .uttxt')].find(x=>x.textContent.includes('حلی'));t.click()})()`);await sleep(400);return J(`document.getElementById('qaOvl').classList.contains('open')`)};
 const n=()=>J(`document.querySelectorAll('#qaChecklist .clRow').length`);
 const day2=()=>J(`(function(){const r='r|rr1|'+isoDate(...(function(d){return [d.getFullYear(),d.getMonth()+1,d.getDate()]})(new Date(Date.now()+864e5)));return (clGet(r)||[]).length})()`);
 out.push('open '+await openIt());const s=[await n()];
 for(let i=0;i<2;i++){await b.tap('#qaChecklist .clEditBtn[data-qaed]');await b.tap('#qaChecklist [data-qadel]');await J("choiceOvl.classList.contains('open')&&document.getElementById('choiceA').click()");await sleep(400);s.push(await n());}
 await b.tap('#qaClose');await b.S('Page.reload');await sleep(2200);await b.tap('.tab[data-view=day]');await openIt();s.push('reload '+await n());
 await J(`document.getElementById('qaClNew').value='تازه'`);await b.tap('#qaChecklist [data-qaadd]');s.push('add '+await n());
 s.push('tomorrow '+await day2());
 console.log(v,out.join(' '),JSON.stringify(s),b.errs);b.close();}));process.exit()})().catch(e=>{console.log(e);process.exit(1)})
