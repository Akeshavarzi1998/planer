  /* ---- quick add parser: understands many ways people say a day and a time (typed or spoken) ----
     «کار با علی هفته بعدی سه شنبه ساعت 15.5»، «پس‌فردا سه و نیم بعدازظهر»، «یه ساعت دیگه زنگ به مامان»،
     «از ۳ تا ۵ کلاس»، «هر دوشنبه باشگاه»، «آخر هفته خرید»، «۱۵ دی تحویل پروژه» */
  const QP_MONTHS = ['فروردین','اردیبهشت','خرداد','تیر','مرداد','شهریور','مهر','آبان','آذر','دی','بهمن','اسفند'];
  const QP_NUM = {'یک':1,'یه':1,'دو':2,'سه':3,'چهار':4,'چار':4,'پنج':5,'شش':6,'شیش':6,'هفت':7,'هشت':8,'نه':9,'ده':10,
    'یازده':11,'دوازده':12,'سیزده':13,'چهارده':14,'پانزده':15,'پونزده':15,'شانزده':16,'شونزده':16,'هفده':17,'هیفده':17,
    'هجده':18,'هیجده':18,'نوزده':19,'بیست':20,'سی':30,'چهل':40,'چهل و پنج':45,'پنجاه':50};
  const QP_PM = 'عصر|شب|بعد ?از ?ظهر|بعدازظهر|ب\\.? ?ظ|غروب|عصری|شبی';
  const QP_AM = 'صبح زود|صبح|صبحی|بامداد|ق\\.? ?ظ';
  const QP_T = '(\\d{1,2})(?:[:.](\\d{1,2}))?(?: و (نیم|ربع))?';
  function qpNorm(s){
    return ' '+normDigits(s).replace(/‌/g,' ').replace(/ي/g,'ی').replace(/ك/g,'ک').replace(/ۀ/g,'ه').replace(/ـ/g,'')
      .replace(/٫/g,'.').replace(/[،,؛]/g,' ، ').replace(/\s+/g,' ').trim()+' ';
  }
  function quickParse(raw, base){
    const now = base || new Date();
    const today = new Date(now.getFullYear(), now.getMonth(), now.getDate());
    let t = qpNorm(qpForeign(String(raw||'')));
    const out = { date:today, h:null, m:0, mins:15, tag:'', priority:0, dayWord:'', recur:null, parts:[] };
    const cut = re=>{ const mm = t.match(re); if(mm) t = t.slice(0, mm.index)+' '+t.slice(mm.index+mm[0].length); t = t.replace(/\s+/g,' '); if(t[0]!==' ') t=' '+t; return mm; };
    let mm;
    // tags and priority
    while((mm = cut(/ #([^\s#]+)/))){ if(!out.tag) out.tag = mm[1]; }
    if((mm = cut(/ !+(?= )/)) || (mm = cut(/ (فوری|خیلی مهم|خیلی خیلی مهم)(?= )/))) out.priority = 3;
    else if((mm = cut(/ (مهم)(?= )/))) out.priority = 2;
    // reminder phrases at the start: «یادم بنداز که …»
    t = t.replace(/^ (یادم بنداز|یادم بیار|یادم باشه|یادت باشه|بهم یادآوری کن|یادآوری کن|یادآوری|یادآور شو)( که)?(?= )/, ' ');
    // weekdays become WD0..WD6 (Sat..Fri) before number words, so «سه شنبه» never turns into «3 شنبه»
    [[1,'یک ?شنبه'],[2,'دو ?شنبه'],[3,'سه ?شنبه'],[4,'چهار ?شنبه|چار ?شنبه'],[5,'پنج ?شنبه'],[0,'شنبه'],[6,'جمعه|جومه']].forEach(([i,re])=>{
      t = t.replace(new RegExp(' (?:'+re+')( ?ها)?(?= )','g'), (m0,pl)=>' WD'+i+(pl?' ها':'')); });
    // number words → digits, only where a time, a length or a count is meant
    const nw = Object.keys(QP_NUM).sort((a,b)=>b.length-a.length).join('|');
    t = t.replace(new RegExp(' (بیست|سی|چهل|پنجاه) و (یک|یه|دو|سه|چهار|پنج|شش|هفت|هشت|نه)(?= )','g'), (m0,a,b)=>' '+(QP_NUM[a]+QP_NUM[b]));
    const after = 'و (?:نیم|ربع)|ساعت|دقیقه|ربع|عصر|صبح|ظهر|بعد ?از ?ظهر|بعدازظهر|شب|(?:روز|هفته|ماه) (?:دیگه|دیگر|بعد)|ب\\.? ?ظ|ق\\.? ?ظ|'+QP_MONTHS.join('|');
    t = t.replace(new RegExp(' ('+nw+')(?= (?:'+after+') )','g'), (m0,w)=>' '+QP_NUM[w]);
    t = t.replace(new RegExp(' ('+nw+'|\\d{1,2}) (تا|الی) ('+nw+')(?= )','g'), (m0,a,p,b)=>' '+(QP_NUM[a]||a)+' '+p+' '+QP_NUM[b]);
    t = t.replace(new RegExp(' ('+nw+') (تا|الی) (?=\\d)','g'), (m0,a,p)=>' '+QP_NUM[a]+' '+p+' ');
    t = t.replace(new RegExp(' (ساعت|تا|الی|از|به) ('+nw+')(?= )','g'), (m0,p,w)=>' '+p+' '+QP_NUM[w]);
    // recurrence
    if((mm = cut(/ (هر روز کاری|روزهای کاری|هر روز|روزانه|همه روزه)(?= )/))){
      out.recur = /کاری/.test(mm[1]) ? { freq:'weekly', dows:[0,1,2,3,4] } : { freq:'daily' };
    } else if((mm = cut(/ هر ((?:WD\d)(?: (?:و|،) WD\d)*)(?= )/))){
      out.recur = { freq:'weekly', dows:mm[1].match(/WD\d/g).map(x=>+x[2]) };
    } else if((mm = cut(/ ((?:WD\d ها)(?: (?:و|،) WD\d ها)*)(?= )/))){
      out.recur = { freq:'weekly', dows:mm[1].match(/WD\d/g).map(x=>+x[2]) };
    } else if((mm = cut(/ هر (\d{1,2}) روز( یک ?بار| یه ?بار)?(?= )/))){
      out.recur = +mm[1]>=2 ? { freq:'interval', every:+mm[1] } : { freq:'daily' };
    } else if((mm = cut(/ (هر هفته|هفته ای یک ?بار|هفته ای یه ?بار)(?= )/))){
      out.recur = { freq:'weekly', dows:null };
    }
    // the day
    let off = null, wd = null, weekOff = null, weekend = false, fixed = null, night = false;
    const sow = addDays(today, -((today.getDay()+1)%7)); // Saturday of this week
    if((mm = cut(/ (پس ?فردا|پسین ?فردا)(?= )/))) off = 2;
    else if((mm = cut(/ فردا(?= )/))) off = 1;
    else if((mm = cut(/ (امروز|همین امروز)(?= )/))) off = 0;
    else if((mm = cut(/ امشب(?= )/))){ off = 0; night = true; }
    if(off==null && (mm = cut(/ (\d{1,3}) روز (?:دیگه|دیگر|بعد)(?= )/))) off = +mm[1];
    if((mm = cut(/ آخر ?(?:این )?هفته(?: (بعد|بعدی|دیگه|آینده))?(?= )/))){ weekend = true; if(mm[1]) weekOff = 1; }
    if(weekOff==null && ((mm = cut(/ (?:(\d{1,2}) )?هفته ی? ?(بعد|بعدی|دیگه|دیگر|آینده|آتی)(?= )/)))) weekOff = mm[1] ? +mm[1] : 1;
    else if((mm = cut(/ (?:این|همین) هفته(?= )/))) weekOff = 0;
    if((mm = cut(/ (?:(\d{1,2}) )?ماه (بعد|بعدی|دیگه|دیگر|آینده)(?= )/))){
      const n = mm[1] ? +mm[1] : 1, [jy,jm,jd] = toJalaali(today.getFullYear(), today.getMonth()+1, today.getDate());
      let y2 = jy, m2 = jm+n; while(m2>12){ m2-=12; y2++; }
      const g = toGregorian(y2, m2, Math.min(jd, jalMonthLength(y2,m2))); fixed = new Date(g[0], g[1]-1, g[2]);
    }
    if((mm = cut(new RegExp(' (\\d{1,2}) ?(?:ام|م|ُم)? ('+QP_MONTHS.join('|')+')(?: ماه)?(?: (1[34]\\d\\d))?(?= )')))){
      const [jy] = toJalaali(today.getFullYear(), today.getMonth()+1, today.getDate());
      const jm = QP_MONTHS.indexOf(mm[2])+1, jd = +mm[1]; let y2 = mm[3] ? +mm[3] : jy;
      if(jd>=1 && jd<=31){ let g = toGregorian(y2, jm, Math.min(jd, jalMonthLength(y2,jm))), d = new Date(g[0], g[1]-1, g[2]);
        if(!mm[3] && d < today){ y2++; g = toGregorian(y2, jm, Math.min(jd, jalMonthLength(y2,jm))); d = new Date(g[0], g[1]-1, g[2]); }
        fixed = d; }
    } else if((mm = cut(/ (?:(1[34]\d\d)\/)?(\d{1,2})\/(\d{1,2})(?= )/))){
      const [jy] = toJalaali(today.getFullYear(), today.getMonth()+1, today.getDate());
      const jm = +mm[2], jd = +mm[3]; let y2 = mm[1] ? +mm[1] : jy;
      if(jm>=1 && jm<=12 && jd>=1 && jd<=31){ let g = toGregorian(y2, jm, Math.min(jd, jalMonthLength(y2,jm))), d = new Date(g[0], g[1]-1, g[2]);
        if(!mm[1] && d < today){ y2++; g = toGregorian(y2, jm, Math.min(jd, jalMonthLength(y2,jm))); d = new Date(g[0], g[1]-1, g[2]); }
        fixed = d; }
    }
    if((mm = cut(/ WD(\d)(?= )/))) wd = +mm[1];
    t = t.replace(/ WD(\d)/g, (m0,i)=>' '+FA_DF[+i]);           // a second weekday stays in the title
    if(wd==null && weekend) wd = 5;                               // «آخر هفته» = Thursday
    let date = today;
    if(fixed) date = fixed;
    else if(wd!=null){
      if(weekOff!=null) date = addDays(sow, 7*weekOff + wd);
      else { date = today; for(let k=0;k<7;k++){ if((date.getDay()+1)%7===wd) break; date = addDays(date,1); } }
      if(off!=null && off>0 && weekOff==null) date = addDays(today, off);   // «فردا» beats a weekday that disagrees
    } else if(weekOff!=null) date = weekOff===0 ? today : (off!=null ? addDays(today, off+7*weekOff) : addDays(sow, 7*weekOff));
    else if(off!=null) date = addDays(today, off);
    const dateSaid = !!(fixed || wd!=null || weekOff!=null || off!=null);
    // the time
    const pmRe = new RegExp('^(?:'+QP_PM+')$'), amRe = new RegExp('^(?:'+QP_AM+')$');
    const tm = (h, mi, half, per)=>{
      h = +h; let m = 0; per = per || per0;
      if(mi!=null && mi!==''){ m = mi.length===1 ? Math.round(+('0.'+mi)*60) : +mi; }
      if(half==='نیم') m += 30; else if(half==='ربع') m += 15;
      if(per){ if(pmRe.test(per) && h<12) h += 12; else if(amRe.test(per) && h===12) h = 0;
        else if(per==='ظهر' && h>=1 && h<=4) h += 12; }
      else if(night && h<12) h += 12;
      else if(h>=1 && h<=5) h += 12;      // «ساعت ۳» almost always means the afternoon
      return (h>23 || m>59) ? null : h*60+m;
    };
    // «فردا شب ساعت ۹»، «عصر ۵»: the part of the day said before the hour
    let per0 = '';
    if((mm = cut(new RegExp(' ('+QP_PM+'|'+QP_AM+'|ظهر) (?=(?:سر )?(?:ساعت )?\\d)')))) per0 = mm[1];
    const P = '(?: ('+QP_PM+'|'+QP_AM+'|ظهر))?';
    let start = null, end = null, rel = false;
    // «یه ساعت دیگه»، «۲۰ دقیقه بعد»، «نیم ساعت دیگه»
    if((mm = cut(/ (\d{1,3}(?:\.\d+)?|نیم|یک ربع|1 ربع|ربع) ?(ساعت|دقیقه)? (?:دیگه|دیگر|بعد)(?= )/)) && (mm[2] || /ربع/.test(mm[1]))){
      let mins = mm[1]==='نیم' ? 30 : /ربع/.test(mm[1]) ? 15 : parseFloat(mm[1])*(mm[2]==='ساعت' ? 60 : 1);
      if(/ربع/.test(mm[1]) && mm[2]==='ساعت') mins = 15;
      const at = now.getHours()*60 + now.getMinutes() + Math.round(mins);
      start = Math.ceil(at/STEP)*STEP; rel = true;
      if(start>=1440){ start -= 1440; date = addDays(today,1); } else if(!dateSaid) date = today;
    }
    // «از ۳ تا ۵»، «۱۵:۳۰ تا ۱۷»، «ساعت ۸ تا ۱۰ صبح»
    if(start==null && (mm = cut(new RegExp(' (?:از )?(?:ساعت )?'+QP_T+P+' (?:تا|الی|-|–) (?:ساعت )?'+QP_T+P+'(?= )')))){
      const per2 = mm[8], per1 = mm[4] || per2;
      start = tm(mm[1], mm[2], mm[3], per1); end = tm(mm[5], mm[6], mm[7], per2 || per1);
      if(start!=null && end!=null && end<=start && end+720>start && end<720) end += 720;
    }
    // «یه ربع به پنج»
    if(start==null && (mm = cut(new RegExp(' (?:1 )?ربع به (?:ساعت )?(\\d{1,2})'+P+'(?= )')))){
      const s = tm(mm[1], null, null, mm[2]); if(s!=null) start = (s-15+1440)%1440;
    }
    if(start==null && ((mm = cut(new RegExp(' (?:سر )?ساعت '+QP_T+P+'(?= )')))
        || (mm = cut(new RegExp(' (\\d{1,2})(?:[:](\\d{2}))(?: و (نیم|ربع))?'+P+'(?= )')))
        || (mm = cut(new RegExp(' (\\d{1,2})(?:[.](\\d{1,2}))?(?: و (نیم|ربع))?'+' ('+QP_PM+'|'+QP_AM+'|ظهر)(?= )')))
        || (mm = cut(new RegExp(' (\\d{1,2})(?:[.](\\d{1,2}))? و (نیم|ربع)()(?= )'))))){
      start = tm(mm[1], mm[2], mm[3], mm[4]);
    }
    if(start!=null && end==null && (mm = cut(new RegExp(' (?:تا|الی) (?:ساعت )?'+QP_T+P+'(?= )')))){
      end = tm(mm[1], mm[2], mm[3], mm[4]);
      if(end!=null && end<=start && end+720>start && end<720) end += 720;
    }
    // only a part of the day: «فردا عصر»، «صبح زود»، «امشب»
    if(start==null){
      if((mm = cut(/ (صبح زود|صبح|ظهر|عصر|بعد ?از ?ظهر|بعدازظهر|غروب)(?= )/))) start = {'صبح زود':420,'صبح':540,'ظهر':720,'عصر':1020,'غروب':1080}[mm[1]] || 900;
      else if(dateSaid && (mm = cut(/ شب(?= )/))) start = 1200;
      else if(night) start = 1200;
    }
    // how long
    if((mm = cut(/ (?:به مدت |مدت )?(\d{1,3}) ?(?:دقیقه|دقیقه ای|دقه|min)(?= )/))) out.mins = +mm[1];
    else if((mm = cut(/ (?:به مدت |مدت )?(\d{1,2}(?:\.\d+)?) ساعت(?:ه)?( و نیم| و ربع)?(?= )/))) out.mins = Math.round(parseFloat(mm[1])*60) + (mm[2] ? (/نیم/.test(mm[2])?30:15) : 0);
    else if((mm = cut(/ (?:به مدت |مدت )?(نیم ?ساعت|نیم ساعته|ربع ساعت|یک ربع|1 ربع)(?= )/))) out.mins = /نیم/.test(mm[1]) ? 30 : 15;
    if(start!=null && end!=null && end>start) out.mins = end-start;
    out.mins = Math.max(5, Math.min(16*60, Math.round(out.mins/STEP)*STEP || STEP));
    if(start!=null){ if(!rel) start = Math.round(start/STEP)*STEP; if(start>=1440) start = 1440-STEP; out.h = Math.floor(start/60); out.m = start%60; }
    if(out.recur && out.recur.freq==='weekly' && !out.recur.dows) out.recur.dows = [ (date.getDay()+1)%7 ];
    if(out.recur && out.recur.freq==='weekly' && wd!=null && out.recur.dows.indexOf(wd)<0) out.recur.dows.push(wd);
    // the title: what is left, without dangling little words
    let s = t.replace(/ ، /g,' ').replace(/\s+/g,' ').trim();
    const edge = /^(در|برای|از|تا|و|به|ساعت|روز|که|سر|حدود|حوالی|ی|-|–|،)$/;
    let w = s ? s.split(' ') : [];
    while(w.length && edge.test(w[0])) w.shift();
    while(w.length && edge.test(w[w.length-1])) w.pop();
    s = w.join(' ');
    // the half-space (ZWNJ) was turned into a space only for matching; put it back inside the title
    const orig = normDigits(qpForeign(String(raw||'')));
    if(orig.indexOf('‌')>=0) s = s.replace(/(\S+) (?=(\S+))/g, (m0,a,b)=> orig.indexOf(a+'‌'+b)>=0 ? a+'‌' : m0);
    out.text = s; out.date = date;
    const dd = Math.round((date - today)/86400000);
    out.dayWord = dd===0 ? 'امروز' : dd===1 ? 'فردا' : dd===2 ? (LANG==='fa'?'پس‌فردا':trText('پس‌فردا')) : DAYS_FULL[(date.getDay()+1)%7];
    out.dateSaid = dateSaid;
    return out;
  }
