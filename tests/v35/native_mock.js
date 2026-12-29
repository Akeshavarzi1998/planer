(function(){
  var O={}, L=localStorage;
  if(!L.getItem('__m')){ L.setItem('__m','1'); var s=O.ls||{}; for(var k in s) L.setItem(k,s[k]); }
  if(O.noNative) return;
  var st=function(k,d){ try{ return JSON.parse(L.getItem('__n_'+k))||d; }catch(e){ return d; } }, sv=function(k,v){ L.setItem('__n_'+k,JSON.stringify(v)); };
  window.__calls=[]; var rec=function(n,a){ window.__calls.push([n,a]); };
  window.__native=st; window.__setNative=sv;
  var N={
    checkPermissionsJson:function(){return '{"display":"granted","exactAlarm":"granted"}'}, requestNotificationsPermission:function(cb){ setTimeout(function(){window.__PlannerNativePermissionResult(cb,'granted','granted')},0) },
    createChannelJson:function(a){rec('channel',a);return '{}'}, scheduleJson:function(a){rec('schedule',a);sv('sched',JSON.parse(a).notifications);return '{}'}, cancelJson:function(a){var q=JSON.parse(a||'{}').notifications||[],i=q.map(function(x){return x.id});sv('sched',st('sched',[]).filter(function(x){return i.indexOf(x.id)<0}));return '{}'}, getPendingJson:function(){return JSON.stringify({notifications:st('sched',[])})}, openNotificationChannelSettingsJson:function(){return '{}'},
    widgetSyncJson:function(a){rec('widget',a);sv('widget',JSON.parse(a));return '{}'}, widgetTakePendingJson:function(){var p=st('pend',[]);sv('pend',[]);return JSON.stringify({pending:p,list:p,items:p})},
    progressJson:function(a){var q=JSON.parse(a||'{}'),l=st('prog',[]);if(q.act)l=l.filter(function(x){return x.ref!==q.ref});if(q.act==='start')l.push({ref:q.ref,title:q.title,at:Date.now(),end:q.end||0});sv('prog',l);return JSON.stringify({list:l})},
    deviceJson:function(){return JSON.stringify(Object.assign({maker:'HUAWEI',model:'NAM-LX9',android:'12',sdk:31,webview:'114.0.1',app:'3.5',family:'huawei',notif:true,exact:false,battery:false,notifVol:60,alarmVol:80,dnd:false,saver:false},st('dev',{})))},
    openSettingsJson:function(a){rec('open',a);return '{"ok":true}'}, copyTextJson:function(a){rec('copy',a);return '{"ok":true}'}, pinWidgetJson:function(a){rec('pin',a);return '{"ok":true}'},
    sysConfigJson:function(a){var c=st('sys',{lang:'fa',widgetOverdue:true,widgetGear:true,widgetDonePos:'last',flow:true,widgetDays:true,widgetQuick:true,cw:''});if(a){var p=JSON.parse(a);rec('sys',a);for(var k in p)c[k]=p[k];sv('sys',c)}return JSON.stringify(Object.assign({sdk:34,tiles:[],canAddTile:true,canPin:true},c))},
    requestAddTileJson:function(){return '{}'}, takeActionJson:function(){var a=st('action','');sv('action','');return JSON.stringify({action:a})}, shortcutsJson:function(a){rec('shortcuts',a);return '{}'},
    dataWrite:function(j){L.setItem('__n_file',j);return '{"ok":true}'}, dataRead:function(){return L.getItem('__n_file')||''},
    storeJson:function(){return '{"store":"bazaar","version":"3.5"}'}, speechJson:function(a){rec('speech',a);return '{"ok":true}'}, rateJson:function(){return '{}'}, pickAttachJson:function(){return '{}'}, openAttachJson:function(){return '{}'}, attCleanupJson:function(){return '{}'}, pickBackupJson:function(){return '{}'},
    autoBackupJson:function(a){rec('backup',a);return '{"ok":true}'}, pruneBackupsJson:function(){return '{}'}, pickBackupDirJson:function(){return '{}'}, releaseBackupDirJson:function(){return '{}'}, writeFileJson:function(a){rec('file',a);return '{"uri":"content://x"}'}, getUriJson:function(){return '{"uri":"content://x"}'}, shareJson:function(){return '{}'},
    printHtml:function(){}, pickSoundJson:function(a){rec('picksound',a);var q=JSON.parse(a);setTimeout(function(){window[q.callback]&&window[q.callback]('content://snd/1','زنگ من')},0);return '{}'}, previewSoundJson:function(a){rec('preview',a);return '{}'}, exitApp:function(){}
  }; window.PlannerNative=N;
})();
;window.PlannerNative.takeActionJson=function(){var a=sessionStorage.getItem('__nextAction')||'';sessionStorage.removeItem('__nextAction');return JSON.stringify({action:a})};window.PlannerNative.speechJson&&0;
;window.__pendingNotifs=function(){return window.__native('sched',[])};window.__NC=[];Object.keys(window.PlannerNative).forEach(function(k){var f=window.PlannerNative[k];window.PlannerNative[k]=function(a){window.__NC.push({m:k,a:a});return f.apply(this,arguments)}});Object.defineProperty(window,'__cfg',{get:function(){return window.__native('sys',{widgetQuick:true})}});
