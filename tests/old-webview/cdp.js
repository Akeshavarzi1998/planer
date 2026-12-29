const {spawn}=require('child_process'),WebSocket=require('ws'),http=require('http'),fs=require('fs'),os=require('os');
const get=u=>new Promise((r,j)=>http.get(u,x=>{let s='';x.on('data',d=>s+=d);x.on('end',()=>{try{r(JSON.parse(s))}catch(e){j(e)}})}).on('error',j));
const sleep=ms=>new Promise(r=>setTimeout(r,ms));
exports.sleep=sleep;
exports.open=async(v,{w=768,h=1024,dpr=1,touch=true}={})=>{
 const port=9000+(+v);
 const bin=v==='999'?'/usr/bin/google-chrome':`${os.homedir()}/w/chr/${v}/chrome-linux/chrome`;
 // a browser closed just before can still hold the port, and then the new one never answers: wait for the port, and start again if needed
 let c,t; for(let n=0;n<3&&!t;n++){
 for(let i=0;i<20;i++){ try{ await get(`http://127.0.0.1:${port}/json`); }catch(e){ break; } await sleep(250); }
 const dir=fs.mkdtempSync(os.tmpdir()+'/c'+v);
 c=spawn(bin,[...(v==='55'?[]:['--headless']),'--no-sandbox','--disable-gpu','--disable-dev-shm-usage','--allow-file-access-from-files','--hide-scrollbars','--remote-debugging-port='+port,'--user-data-dir='+dir,`--window-size=${w},${h}`,'about:blank'],{stdio:'ignore',env:Object.assign({},process.env,+v<65?{LD_LIBRARY_PATH:os.homedir()+'/w/gc/lib'}:{})});
 for(let i=0;i<60;i++){ try{ t=(await get(`http://127.0.0.1:${port}/json`)).find(x=>x.type==='page'&&!/^chrome-ext/.test(x.url)); if(t)break;}catch(e){} await sleep(250);} if(!t) c.kill('SIGKILL'); }
 if(!t) throw Error('no start '+v);
 const ws=new WebSocket(t.webSocketDebuggerUrl,{perMessageDeflate:false}); await new Promise(r=>ws.on('open',r));
 let id=0;const pend={},errs=[];
 ws.on('message',m=>{m=JSON.parse(m); if(m.id){pend[m.id]&&pend[m.id](m);delete pend[m.id];} else if(m.method==='Runtime.exceptionThrown'){const e=m.params.exceptionDetails;errs.push(`${e.text} ${e.exception&&e.exception.description||''} @${(e.url||'').split('/').pop()}:${e.lineNumber+1}`.slice(0,400));} else if(m.method==='Page.javascriptDialogOpening') S('Page.handleJavaScriptDialog',{accept:true});});
 const S=(method,params={})=>new Promise(r=>{pend[++id]=r;ws.send(JSON.stringify({id,method,params}));});
 await S('Page.enable');await S('Runtime.enable');
 await S('Emulation.setDeviceMetricsOverride',{width:w,height:h,deviceScaleFactor:dpr,mobile:true}); if(touch) await S('Emulation.setTouchEmulationEnabled',{enabled:true});
 return {S,errs,
  init:s=>S('Page.addScriptToEvaluateOnNewDocument',{source:s}).then(r=>r.error?S('Page.addScriptToEvaluateOnLoad',{scriptSource:s}):r),
  go:async(u,ms=1800)=>{await S('Page.navigate',{url:u});await sleep(ms);},
  ev:async e=>{const r=await S('Runtime.evaluate',{expression:+v<65?'Promise.resolve(eval('+JSON.stringify(e)+'))':e,returnByValue:true,awaitPromise:true});if(!r.result)return 'PROTO '+JSON.stringify(r.error);if(r.result.exceptionDetails)return 'EXC '+JSON.stringify(r.result.exceptionDetails.exception&&r.result.exceptionDetails.exception.description||r.result.exceptionDetails.text);return r.result.result.value;},
  tap:async sel=>{const r=await S('Runtime.evaluate',{expression:`(function(){var e=document.querySelector(${JSON.stringify(sel)});if(!e)return null;e.scrollIntoView({block:'center'});var b=e.getBoundingClientRect();return [b.left+b.width/2,b.top+b.height/2]})()`,returnByValue:true});const p=r.result.result.value;if(!p)return false;if(+v<65){await S('Runtime.evaluate',{expression:`document.querySelector(${JSON.stringify(sel)}).click()`});await sleep(500);return true;}
    await S('Input.dispatchTouchEvent',{type:'touchStart',touchPoints:[{x:p[0],y:p[1]}]});await S('Input.dispatchTouchEvent',{type:'touchEnd',touchPoints:[]});await sleep(500);return true;},
  shot:async f=>{const r=await S('Page.captureScreenshot',{format:'png'});fs.writeFileSync(f,Buffer.from(r.result.data,'base64'));},
  close:()=>{ws.close();c.kill('SIGKILL');}};
};
