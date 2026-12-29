//drives the real UI by touch on several engines and photographs each screen
const {open,sleep}=require('./cdp.js'),fs=require('fs');const [,,app,tag,w,h,...vs]=process.argv;
const seed=fs.readFileSync(app+'/tools-demo/demo-seed.js','utf8');
(async()=>{await Promise.all(vs.map(async v=>{const b=await open(v,{w:+w,h:+h});let n=0;const log=[];
 await b.init("try{if(!sessionStorage.s){sessionStorage.s=1;localStorage.setItem('plannerOnboarded','1');localStorage.setItem('plannerFirstUseAt','1');"+(process.env.PREF?`localStorage.setItem('plannerPrefs',${JSON.stringify(process.env.PREF)});`:'')+"}}catch(e){}"+(process.env.SEED?';'+seed+";try{localStorage.setItem('plannerOnboarded','1')}catch(e){}":''));
 await b.go('file://'+app+'/app/src/main/assets/index.html',2500);
 const S=async t=>b.shot(`/tmp/s/${tag}-${v}-${t}.png`);
 const chk=async(t,e)=>{const r=await b.ev(e);log.push(t+'='+r);};
 for(const t of ['Day','Month','Year','Report','Week']){ const sel=await b.ev(`(function(){var x=[].slice.call(document.querySelectorAll('.tab')).find(function(e){return (e.dataset.v||e.dataset.view||e.id||'').toLowerCase().indexOf('${t}'.toLowerCase())>=0});if(!x)return '';x.setAttribute('data-tt','${t}');return '[data-tt=${t}]'})()`);
  const ok=sel&&await b.tap(sel);await sleep(500);log.push(t+':'+ok+':'+await b.ev("(document.querySelector('.view.active')||{}).id"));await S(t);}
 globalThis.X=[b,S,log]; await require('./steps.js')(b,S,log,sleep);
 console.log(v,log.join(' | '),'ERRS',b.errs);b.close();}));process.exit()})().catch(e=>{console.log(e);process.exit(1)})
