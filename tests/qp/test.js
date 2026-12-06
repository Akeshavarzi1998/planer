const fs=require('fs');
const html=fs.readFileSync(__dirname+'/../../app/src/main/assets/index.html','utf8');
function grab(name){ const i=html.indexOf('function '+name+'('); if(i<0) throw name; let j=html.indexOf('{',i),d=0,k=j; for(;k<html.length;k++){ if(html[k]=='{')d++; else if(html[k]=='}'){d--; if(!d)break;} } return html.slice(i,k+1); }
let src=['jalCal','g2d','d2g','jdiv','jmod','toJalaali','toGregorian','jalMonthLength','normDigits'].map(grab).join('\n');
// helper constants used by jalCal
const m=html.match(/var breaks = \[[^\]]*\]/); if(m) src = m[0]+';\n'+src;
src += `\nconst addDays = (date, n) => { const d = new Date(date); d.setDate(d.getDate()+n); return d; };\nconst STEP=5, LANG='fa', FA_DF=['شنبه','یک‌شنبه','دوشنبه','سه‌شنبه','چهارشنبه','پنج‌شنبه','جمعه'], DAYS_FULL=FA_DF; function trText(s){return s} function qpForeign(t){return t}\n`;
{ const a=html.indexOf('  /* ---- quick add parser'), b=html.indexOf('  function qaDayText'); src += html.slice(a,b); }
src += '\nmodule.exports={quickParse,toJalaali};';
fs.writeFileSync(require('os').tmpdir()+'/qp_mod.js',src);
const {quickParse,toJalaali}=require(require('os').tmpdir()+'/qp_mod.js');
const base=new Date(2026,11,6,10,7); // Sunday 15 Azar 1405, 10:07

const p2=n=>String(n).padStart(2,'0');
function show(q){ const [jy,jm,jd]=toJalaali(q.date.getFullYear(),q.date.getMonth()+1,q.date.getDate());
  return `${jy}/${jm}/${jd} ${q.dayWord}`+(q.h!=null?` ${p2(q.h)}:${p2(q.m)} ${q.mins}m`:' --')+(q.recur?' R:'+JSON.stringify(q.recur):'')+(q.tag?' #'+q.tag:'')+(q.priority?' !'+q.priority:'')+` «${q.text}»`; }
const cases=process.argv.slice(2).length?process.argv.slice(2):fs.readFileSync(__dirname+'/cases.txt','utf8').split('\n').filter(Boolean);
console.log('base',base.toString(), 'dow', (base.getDay()+1)%7);
for(const c of cases){ const [inp,exp]=c.split(' => '); const r=show(quickParse(inp,base)); const ok=!exp||r===exp; if(!ok) process.exitCode=1; console.log((ok?'ok  ':'FAIL')+' '+inp+'\n      '+r+(ok?'':'\n   exp '+exp)); }
