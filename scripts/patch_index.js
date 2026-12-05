'use strict';

const fs = require('node:fs');
const path = process.argv[2];

if (!path) throw new Error('index.html path is required');

let html = fs.readFileSync(path, 'utf8');

function replaceOnce(before, after, label) {
  const first = html.indexOf(before);
  if (first < 0) throw new Error(`Unable to patch ${label}: source pattern not found`);
  if (html.indexOf(before, first + before.length) >= 0) {
    throw new Error(`Unable to patch ${label}: source pattern is not unique`);
  }
  html = html.slice(0, first) + after + html.slice(first + before.length);
}

replaceOnce(
  '<meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">',
  '<meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">\n' +
    '<meta http-equiv="Content-Security-Policy" content="default-src \'self\' data: blob:; script-src \'self\' \'unsafe-inline\'; style-src \'self\' \'unsafe-inline\' https://fonts.googleapis.com; font-src \'self\' data: https://fonts.gstatic.com; img-src \'self\' data: blob:; connect-src \'none\'; frame-src \'none\'; object-src \'none\'; base-uri \'none\'; form-action \'none\'">',
  'content security policy'
);

replaceOnce(
  '<script>',
  '<script src="./capacitor-bridge.js"></script>\n<script>',
  'native bridge script'
);

replaceOnce(
  '      const out = [], now = Date.now(), HORIZON = now + 45*86400000;',
  '      const out = [], now = Date.now();',
  'notification horizon declaration'
);

replaceOnce(
  '          if(t > now+30000 && t < HORIZON){',
  '          if(t > now+30000){',
  'notification horizon condition'
);

replaceOnce(
  `    async function ensurePermission(){
      const ln = LN(); if(!ln) return false;
      try{
        let p = await ln.checkPermissions();
        if(p.display !== 'granted') p = await ln.requestPermissions();
        return p.display === 'granted';
      }catch(e){ return false; }
    }`,
  `    let lastPermission = { display:'denied', exactAlarm:'denied' };
    function fullyGranted(p){ return !!p && p.display === 'granted' && p.exactAlarm === 'granted'; }
    function permissionReason(){ return lastPermission.exactAlarm !== 'granted' ? 'exact' : 'perm'; }
    async function ensurePermission(){
      const ln = LN(); if(!ln) return false;
      try{
        let p = await ln.checkPermissions();
        if(!fullyGranted(p)) p = await ln.requestPermissions();
        lastPermission = p || { display:'denied', exactAlarm:'denied' };
        return fullyGranted(lastPermission);
      }catch(e){
        lastPermission = { display:'denied', exactAlarm:'denied' };
        return false;
      }
    }`,
  'permission enforcement'
);

replaceOnce(
  '      const ok = await ensurePermission(); if(!ok) return;',
  '      const ok = await ensurePermission(); if(!ok){ await cancelAll(); return; }',
  'reschedule permission failure'
);

replaceOnce(
  '      const notifications = list.slice(0,300).map(x=>({',
  '      const notifications = list.map(x=>({',
  'notification count cap'
);

replaceOnce(
  `      const ok = await ensurePermission(); if(!ok) return { ok:false, reason:'perm' };`,
  `      const ok = await ensurePermission(); if(!ok) return { ok:false, reason:permissionReason() };`,
  'test permission reason'
);

replaceOnce(
  'id:1799999999',
  'id:2000000000',
  'reserved test notification id'
);

replaceOnce(
  `    enBtn.onclick = async ()=>{
      const c = window.PlannerNotify.getCfg();
      if(!c.enabled && window.PlannerNotify.isNative()){ await window.PlannerNotify.ensurePermission(); }
      window.PlannerNotify.setCfg({ enabled: !c.enabled }); paint();
    };`,
  `    enBtn.onclick = async ()=>{
      const c = window.PlannerNotify.getCfg();
      if(!c.enabled && window.PlannerNotify.isNative()){
        const ok = await window.PlannerNotify.ensurePermission();
        if(!ok){ testMsg.textContent = 'برای فعال‌سازی، مجوز اعلان و یادآوری دقیق را بده.'; paint(); return; }
      }
      window.PlannerNotify.setCfg({ enabled: !c.enabled }); paint();
    };`,
  'enable-reminders permission gate'
);

replaceOnce(
  `      else if(r.reason==='perm') testMsg.textContent = 'دسترسی اعلان داده نشد. از تنظیمات گوشی اجازه بده.';`,
  `      else if(r.reason==='exact') testMsg.textContent = 'برای اجرای دقیق یادآوری، مجوز «Alarms & reminders» را فعال کن.';
      else if(r.reason==='perm') testMsg.textContent = 'دسترسی اعلان داده نشد. از تنظیمات گوشی اجازه بده.';`,
  'exact-alarm denial message'
);

fs.writeFileSync(path, html, 'utf8');
