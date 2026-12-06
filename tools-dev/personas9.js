// 3.1.3 additions: prayer times (off by default), busy-day warning, labelled mic, rating card
module.exports = [
{ id:'p1', who:'زهرا – روشن کردن اوقات شرعی، شهر مشهد، افزودن عشا', w:390, h:800, native:true, demo:true,
  run: async H=>{
    await H.step('day',()=>document.querySelector('.tab[data-view="day"]').click());
    const off = await H.step('off',()=>!!document.querySelector('#dayFocus .prayLine')); H.expect(!off, 'prayer line visible while off');
    await H.step('settings',()=>{ document.getElementById('openSettingsBtn') ? document.getElementById('openSettingsBtn').click() : null; });
    await H.step('acc',()=>document.querySelector('#accFeatures .accHead').click());
    await H.step('on',()=>__T.tap('#accFeatures .toggle[data-f="prayer"]'));
    await H.step('city',()=>{ const s=document.getElementById('prayerCity'); s.value='mashhad'; s.dispatchEvent(new Event('change')); });
    await H.step('isha',()=>__T.tap('#prayerPick [data-pt="isha"]'));
    await H.shot('settings');
    await H.step('close',()=>{ document.querySelectorAll('.ovl.open').forEach(o=>o.classList.remove('open')); document.querySelector('.tab[data-view="day"]').click(); });
    const t = await H.step('line',()=>{ const l=document.querySelector('#dayFocus .prayLine'); return l ? l.textContent : null; });
    H.note('line: '+t); H.expect(t && /مشهد/.test(t) && /عشا/.test(t) && /صبح/.test(t), 'prayer line wrong: '+t);
    await H.shot('day');
    await H.layout('day');
  } },
{ id:'b2', who:'امید – روز شلوغ با سقف ۴ ساعت، انتقال پیشنهادی و برگرداندن', w:390, h:800, native:true, demo:true, ls:{ plannerBusy:'{"cap":4}' },
  run: async H=>{
    await H.step('day',()=>document.querySelector('.tab[data-view="day"]').click());
    for(const s of ['ساعت ۹ تا ۱۲ گزارش','ساعت ۱۳ تا ۱۵ جلسه','کار کم اهمیت خرید']) await H.step('add',(s)=>{ __T.type('#quickAddInput',s); document.getElementById('quickAddBtn').click(); }, s);
    await H.wait(600);
    const c = await H.step('card',()=>{ const b=document.querySelector('#dayBusy .busyCard'); return b ? b.textContent : null; });
    H.note('card: '+c); H.expect(c && /روز شلوغ/.test(c), 'busy card missing');
    await H.shot('busy');
    const before = await H.step('n',()=>JSON.stringify(__T.data()).length);
    await H.step('move',()=>__T.tap('#dayBusy [data-busymove]')); await H.wait(800);
    const msg = await H.step('toast',()=>{ const t=document.getElementById('toast'); return t ? t.textContent : ''; }); H.note('toast: '+msg);
    await H.shot('moved');
    const gone = await H.step('gone',()=>!!document.querySelector('#dayBusy .busyCard')); H.note('card after move: '+gone);
    await H.step('undo',()=>document.querySelector('#toast .undoBtn').click()); await H.wait(600);
    const back = await H.step('back',()=>JSON.stringify(__T.data()).length); H.expect(back===before, 'undo did not restore: '+before+' vs '+back);
    await H.layout('day');
  } },
{ id:'m1', who:'سارا – دکمهٔ گفتار با برچسب', w:360, h:760, native:true, demo:true,
  run: async H=>{
    await H.step('day',()=>document.querySelector('.tab[data-view="day"]').click());
    const l = await H.step('lbl',()=>{ const m=document.querySelector('#viewDay .qaMic'); return m ? m.textContent+'|'+getComputedStyle(m).display : null; });
    H.note('mic: '+l); H.expect(l && /ثبت با صدا/.test(l), 'mic label missing');
    await H.page.evaluate(()=>{ window.__nextSpeech={ok:true,text:'فردا ساعت ده دندانپزشکی'}; });
    await H.shot('mic');
    await H.step('listen',()=>{ document.querySelector('#viewDay .qaMic').classList.add('on'); document.querySelector('#viewDay .qaMic .micLbl').textContent='می‌شنوم…'; });
    await H.shot('listening');
    await H.layout('day');
  } }
];
