/* Demo data: a simulated power user ("نیما"، پژوهشگر و بنیان‌گذار یک استارتاپ) who has used the planner for ~5 months.
   Runs before the app, in an in-memory storage, so the real planner data in this browser is never read or changed. */
(function(){
  var mem = {}, P = 'plannerDemo:';
  function mk(){ return { getItem:function(k){ return Object.prototype.hasOwnProperty.call(mem,k) ? mem[k] : null; },
    setItem:function(k,v){ mem[k]=String(v); }, removeItem:function(k){ delete mem[k]; }, clear:function(){ mem={}; },
    key:function(i){ return Object.keys(mem)[i]||null; }, get length(){ return Object.keys(mem).length; } }; }
  try{ Object.defineProperty(window,'localStorage',{ value: mk(), configurable:true }); }catch(e){}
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
      {id:'r-plant',text:'آب دادن گل‌ها',freq:'interval',every:3,dows:[],dow:0,priority:1,startISO:s0,remN:1}
    ],
    habits:[{id:'h-water',name:'۸ لیوان آب',emoji:'💧'},{id:'h-read',name:'۲۰ صفحه کتاب',emoji:'📚'},{id:'h-med',name:'۱۰ دقیقه مدیتیشن',emoji:'🧘'},{id:'h-sleep',name:'خواب قبل از ۱۲',emoji:'🌙'}],
    countdowns:[{id:'c1',text:'ارائه در کنفرانس',iso:iso(in12)},{id:'c2',text:'پایان دور جذب سرمایه',iso:iso(in40)},{id:'c3',text:'تحویل گزارش فصلی',iso:iso(in3)}] };
  var LS = window.localStorage;
  LS.setItem('plannerEntries', JSON.stringify(data));
  LS.setItem('plannerTags', JSON.stringify(['کار','شخصی','ورزش','مطالعه','خانواده']));
  LS.setItem('plannerWelcomeDone','1'); LS.setItem('plannerFirstUseAt', String(start.getTime()));
  LS.setItem('plannerLastBackupAt', String(today.getTime()-2*864e5));
  LS.setItem('plannerPrefs', JSON.stringify({ accent:'olive', style:'glass', gridStart:6, gridEnd:24, rowH:'m' }));
  window.__plannerDemo = true;
})();
