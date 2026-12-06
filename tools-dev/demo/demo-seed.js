/* Demo data: a simulated power user ("نیما"، پژوهشگر و بنیان‌گذار یک استارتاپ) who has used the planner for ~5 months.
   Runs before the app, in an in-memory storage, so the real planner data in this browser is never read or changed. */
(function(){
  // the demo keeps its own data in this tab's sessionStorage, so a reload (e.g. after changing the language) keeps it,
  // and the real planner data of this browser is never read or changed
  var SK = 'plannerDemoMem', mem = {};
  try{ mem = JSON.parse(sessionStorage.getItem(SK)||'{}') || {}; }catch(e){ mem = {}; }
  function persist(){ try{ sessionStorage.setItem(SK, JSON.stringify(mem)); }catch(e){} }
  function mk(){ return { getItem:function(k){ return Object.prototype.hasOwnProperty.call(mem,k) ? mem[k] : null; },
    setItem:function(k,v){ mem[k]=String(v); persist(); }, removeItem:function(k){ delete mem[k]; persist(); }, clear:function(){ mem={}; persist(); },
    key:function(i){ return Object.keys(mem)[i]||null; }, get length(){ return Object.keys(mem).length; } }; }
  try{ Object.defineProperty(window,'localStorage',{ value: mk(), configurable:true }); }catch(e){}
  if(mem.plannerEntries){ window.__plannerDemo = true; return; }
  var seed = 20261205; function rnd(){ seed = (seed*1103515245+12345) & 0x7fffffff; return seed/0x7fffffff; }
  function pad(n){ return (n<10?'0':'')+n; }
  function iso(d){ return d.getFullYear()+'-'+pad(d.getMonth()+1)+'-'+pad(d.getDate()); }
  var today = new Date(); today.setHours(0,0,0,0);
  var start = new Date(today); start.setDate(start.getDate()-150);
  var entries = {}, untimed = {}, recurEx = {}, notes = {}, checklists = {}, habitLog = {};
  function block(d, h, m, mins, o){ var t0 = h*60+m; for(var t=t0; t<t0+mins; t+=5){ entries[iso(d)+'-'+Math.floor(t/60)+'-'+(t%60)] = o; } return iso(d)+'-'+h+'-'+m; }
  var deep = ['نوشتن فصل ۳ مقاله','تحلیل داده‌های آزمایش','طراحی معماری سرویس پرداخت','بازنویسی الگوریتم پیشنهاددهنده','آماده‌سازی ارائهٔ سرمایه‌گذار','مرور کد تیم','مدل‌سازی هزینه‌ها','نوشتن مستند API'];
  var after = ['تماس با مشتری','مصاحبهٔ استخدامی','پاسخ ایمیل‌ها','جلسه با مشاور','کلاس زبان آلمانی','بررسی شاخص‌های رشد'];
  var unt = ['خرید هدیه تولد مادر','تمدید دامنه سایت','پرداخت قبض','رزرو بلیت قطار','کتاب «تفکر، سریع و کند» فصل ۵','تعویض روغن ماشین','نوبت دندانپزشکی','بک‌آپ لپ‌تاپ'];
  var noteTxt = ['ایدهٔ خوب: کش کردن نتیجهٔ مدل برای کاربران تکراری.','جلسهٔ سرمایه‌گذار مثبت بود؛ هفتهٔ بعد پیگیری.','خستگی زیاد؛ فردا کار عمیق را زودتر شروع کنم.','رکورد شخصی دویدن: ۵ کیلومتر در ۲۴ دقیقه 🎉','مقاله برای داوری ارسال شد.'];
  for(var d = new Date(start); d <= new Date(today.getTime()+6*864e5); d.setDate(d.getDate()+1)){
    var past = d < today, isToday = iso(d)===iso(today), dow = (d.getDay()+1)%7, fri = dow===6;
    var doneP = function(p){ return past ? rnd() < p : (isToday ? rnd() < 0.45 : false); };
    if(!fri){
      block(d,7,0,60,{ text:'مطالعهٔ مقاله‌های جدید', done:doneP(.82), priority:0, color:'blue', tag:'مطالعه' });
      var k = block(d,9,0,150,{ text:deep[Math.floor(rnd()*deep.length)], done:doneP(.86), priority:rnd()<.4?3:2, color:'purple', tag:'کار' });
      if(rnd()<.35) checklists['t|'+k] = [{id:'c'+k+1,text:'جمع‌کردن منابع',done:past},{id:'c'+k+2,text:'پیش‌نویس',done:past&&rnd()<.9},{id:'c'+k+3,text:'بازبینی',done:past&&rnd()<.7}];
      if(rnd()<.7) block(d,16,0,[30,45,60,90][Math.floor(rnd()*4)],{ text:after[Math.floor(rnd()*after.length)], done:doneP(.78), priority:rnd()<.2?2:0, color:'orange', tag:'کار' });
      if(rnd()<.5) block(d,12,30,5,{ text:'نوشیدن آب و کشش', done:doneP(.7), priority:1, tag:'شخصی' });
      block(d,22,0,15,{ text:'مرور روز و برنامهٔ فردا', done:doneP(.8), priority:0, color:'green', tag:'شخصی' });
    } else {
      block(d,10,0,120,{ text:'کوه‌پیمایی با دوستان', done:doneP(.75), priority:0, color:'green', tag:'ورزش' });
      block(d,18,0,90,{ text:'وقت خانواده', done:doneP(.9), priority:2, color:'pink', tag:'خانواده' });
    }
    if(rnd()<.45){ var t = unt[Math.floor(rnd()*unt.length)]; untimed[iso(d)] = [{ id:'u'+iso(d), text:t, done:doneP(.75), priority:rnd()<.25?3:(rnd()<.5?1:0), tag:'شخصی' }]; }
    if(past){ if(rnd()<.88) recurEx['r-run|'+iso(d)] = {done:true}; if(dow%2===0 && rnd()<.9) recurEx['r-team|'+iso(d)] = {done:true};
      if((Math.round((d-start)/864e5))%3===0 && rnd()<.8) recurEx['r-plant|'+iso(d)] = {done:true}; }
    if(past && rnd()<.12) notes[iso(d)] = noteTxt[Math.floor(rnd()*noteTxt.length)];
    if(past || isToday){ [['h-water',.8],['h-read',.7],['h-med',.6],['h-sleep',.55]].forEach(function(h){ if(rnd()<h[1]){ (habitLog[h[0]] = habitLog[h[0]]||{})[iso(d)] = true; } }); }
  }
  var s0 = iso(start), in12 = new Date(today.getTime()+12*864e5), in40 = new Date(today.getTime()+40*864e5), in3 = new Date(today.getTime()+3*864e5);
  var data = { slotStep:5, entries:entries, untimed:untimed, recurEx:recurEx, notes:notes, checklists:checklists, habitLog:habitLog,
    backlog:[{id:'b1',text:'یادگیری Rust'},{id:'b2',text:'نوشتن پست وبلاگ دربارهٔ معماری'},{id:'b3',text:'سفر یزد'},{id:'b4',text:'بازطراحی لوگو'}],
    recurring:[
      {id:'r-run',text:'دویدن صبحگاهی',desc:'پارک نزدیک خانه، ۵ کیلومتر',freq:'daily',dows:[],dow:0,priority:2,startISO:s0,h:6,m:0,mins:45,remN:2,color:'teal',tag:'ورزش'},
      {id:'r-team',text:'جلسهٔ تیم',desc:'لینک جلسه در تقویم تیم',freq:'weekly',dows:[0,2,4],dow:0,priority:2,startISO:s0,h:14,m:0,mins:30,remN:2,color:'yellow',tag:'کار'},
      {id:'r-plant',text:'آب دادن گل‌ها',freq:'interval',every:3,dows:[],dow:0,priority:1,startISO:s0,remN:2,remT:['08:30','20:00']}
    ],
    habits:[{id:'h-water',name:'۸ لیوان آب',emoji:'💧'},{id:'h-read',name:'۲۰ صفحه کتاب',emoji:'📚'},{id:'h-med',name:'۱۰ دقیقه مدیتیشن',emoji:'🧘'},{id:'h-sleep',name:'خواب قبل از ۱۲',emoji:'🌙'}],
    countdowns:[{id:'c1',text:'ارائه در کنفرانس',iso:iso(in12)},{id:'c2',text:'پایان دور جذب سرمایه',iso:iso(in40)},{id:'c3',text:'تحویل گزارش فصلی',iso:iso(in3)}] };
  var LS = window.localStorage;
  LS.setItem('plannerEntries', JSON.stringify(data));
  // tick history like the app records it: mostly on time, some entered late, two quick bursts
  (function(){
    function cy(str, seed){ var h1 = 0xdeadbeef ^ (seed||0), h2 = 0x41c6ce57 ^ (seed||0);
      for(var i=0, ch; i<str.length; i++){ ch = str.charCodeAt(i); h1 = Math.imul(h1 ^ ch, 2654435761); h2 = Math.imul(h2 ^ ch, 1597334677); }
      h1 = Math.imul(h1 ^ (h1>>>16), 2246822507) ^ Math.imul(h2 ^ (h2>>>13), 3266489909);
      h2 = Math.imul(h2 ^ (h2>>>16), 2246822507) ^ Math.imul(h1 ^ (h1>>>13), 3266489909);
      return 4294967296 * (2097151 & h2) + (h1>>>0); }
    function km(k){ var p = k.split('-').map(Number); return new Date(p[0],p[1]-1,p[2],p[3],p[4]).getTime(); }
    var evs = [], keys = Object.keys(entries).sort(function(a,b){ return km(a)-km(b); }), cur = null, nowMs = Date.now();
    keys.forEach(function(k){ var e = entries[k], day = k.split('-').slice(0,3).join('-');
      if(cur && cur.day===day && cur.x===e.text && km(k)===cur.last+5*60000){ cur.last = km(k); cur.n++; return; }
      cur = { first:k, day:day, x:e.text, last:km(k), n:1, done:!!e.done }; if(e.done) evs.push(cur); });
    var out = [];
    evs.forEach(function(b){ var s = km(b.first), e = b.last+5*60000, r = rnd(), t;
      if(r<0.08) t = e + (26+rnd()*30)*3600000; else if(r<0.12) t = s - (20+rnd()*60)*60000; else t = e - rnd()*10*60000 + rnd()*50*60000;
      if(t < nowMs) out.push({ r:'t|'+b.first, a:'done', n:b.n, s:s, e:s+b.n*5*60000, t:Math.round(t) }); });
    Object.keys(untimed).forEach(function(d){ (untimed[d]||[]).forEach(function(it){ if(!it.done) return; var p = d.split('-').map(Number), s = new Date(p[0],p[1]-1,p[2]).getTime();
      out.push({ r:'u|'+d+'|'+it.id, a:'done', s:s, e:s+864e5, t:Math.round(s + (10+rnd()*11)*3600000) }); }); });
    Object.keys(recurEx).forEach(function(k){ if(!recurEx[k].done) return; var p = k.split('|')[1].split('-').map(Number), s = new Date(p[0],p[1]-1,p[2]).getTime();
      var h = k.indexOf('r-run')===0 ? 6 : k.indexOf('r-team')===0 ? 14 : null;
      var st = h!=null ? s + h*3600000 : s, en = h!=null ? st + (h===6?45:30)*60000 : s+864e5;
      out.push({ r:'r|'+k, a:'done', s:st, e:en, t:Math.round(h!=null ? en - rnd()*5*60000 + rnd()*20*60000 : s + (17+rnd()*4)*3600000) }); });
    // two evenings where many tasks were ticked in one go
    [9, 23].forEach(function(back){ var d = new Date(today); d.setDate(d.getDate()-back); d.setHours(23,40,0,0);
      out.filter(function(ev){ return ev.s>=d.getTime()-24*3600000 && ev.s<d.getTime(); }).slice(0,7).forEach(function(ev,i){ ev.t = d.getTime() + i*9000; }); });
    out.sort(function(a,b){ return a.t-b.t; });
    var h = '0'; out.forEach(function(ev){ h = String(cy(h + JSON.stringify(ev))); ev.h = h; });
    LS.setItem('plannerAudit', JSON.stringify({ since: start.getTime(), ev: out, h: h, base: '0' }));
  })();
  LS.setItem('plannerTags', JSON.stringify(['کار','شخصی','ورزش','مطالعه','خانواده']));
  LS.setItem('plannerWelcomeDone','1'); LS.setItem('plannerFirstUseAt', String(start.getTime()));
  LS.setItem('plannerLastBackupAt', String(today.getTime()-2*864e5));
  LS.setItem('plannerPrefs', JSON.stringify({ accent:'olive', style:'glass', gridStart:6, gridEnd:24, rowH:'m', pastLvl:55, lang:'fa' }));
  LS.setItem('plannerBadgesSeen','first,done10,done50,done100,done500,streak3,streak7,habit7,early');
  // some challenge history and focus rounds, so points and level look like 5 months of use
  var G = { ch:{}, wk:{}, pomo:{}, frozen:{}, shields:1, shieldAt:7, lastLevel:0, weekGoal:20 };
  for(var i=1;i<=150;i++){ var dd = new Date(today); dd.setDate(dd.getDate()-i); var k = iso(dd);
    if(rnd()<0.7) G.ch[k] = rnd()<0.5 ? ['done3','plan'] : ['done3'];
    if(rnd()<0.35) G.pomo[k] = 1 + Math.floor(rnd()*3);
    if(dd.getDay()===6 && rnd()<0.6) G.wk[k] = 1; }
  LS.setItem('plannerGame', JSON.stringify(G));
  window.__plannerDemo = true;
})();
