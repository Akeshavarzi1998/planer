  /* ===================== v2.1: language (fa / en / ru / ar) ===================== */
  // The app is written in Persian. For other languages the screen text is translated as it is drawn:
  // whole strings first, then "{0}" templates, then known phrases inside longer strings.
  // Text the user typed is wrapped in <bdi class="u"> and is never touched.
  const I18N_RTL = LANG==='fa' || LANG==='ar';
  const I18N = (function(){
    if(LANG==='fa') return null;
    const col = {en:1, ru:2, ar:3}[LANG];
    const exact = new Map(), tpl = [];
    for(const line of I18N_TSV.split('\n')){
      const p = line.split('\t'); if(p.length<4 || !p[0]) continue;
      const k = p[0].trim(), v = p[col].trim(); if(!v) continue;
      if(/\{\d\}/.test(k)){
        const parts = k.split(/(\{\d\})/), idx = [];
        let rx = '^';
        for(const s of parts){ const m = /^\{(\d)\}$/.exec(s); if(m){ rx += '(.+?)'; idx.push(+m[1]); } else rx += s.replace(/[.*+?^${}()|[\]\\]/g,'\\$&'); }
        tpl.push({ rx:new RegExp(rx+'$'), idx, v });
      } else exact.set(k, v);
    }
    // phrases for replacing inside longer strings: longest first, only whole Persian words
    const keys = [...exact.keys()].filter(k=>/[؀-ۿ]/.test(k) && k.length>1 && !/[\n]/.test(k)).sort((a,b)=>b.length-a.length);
    const L = '\\u0600-\\u06FF\\u200c';
    const frag = keys.length ? new RegExp('(?<!['+L+'])('+keys.map(k=>k.replace(/[.*+?^${}()|[\]\\]/g,'\\$&')).join('|')+')(?!['+L+'])','g') : null;
    tpl.sort((a,b)=>b.rx.source.length-a.rx.source.length);
    return { exact, tpl, frag };
  })();
  const DIGITS = { fa:'۰۱۲۳۴۵۶۷۸۹', ar:'٠١٢٣٤٥٦٧٨٩' };
  function locDigits(s){
    s = String(s);
    if(LANG==='fa') return s.replace(/[0-9]/g, d => DIGITS.fa[d]);
    if(LANG==='ar') return s.replace(/[0-9۰-۹]/g, d => DIGITS.ar[/[0-9]/.test(d) ? d : DIGITS.fa.indexOf(d)]);
    return s.replace(/[۰-۹]/g, d => DIGITS.fa.indexOf(d)).replace(/[٠-٩]/g, d => DIGITS.ar.indexOf(d))
            .replace(/٪/g,'%').replace(/،\s*/g,', ').replace(/؛\s*/g,'; ').replace(/؟/g,'?').replace(/٫/g,'.').replace(/«/g,'“').replace(/»/g,'”');
  }
  function trText(s){
    if(!I18N || s==null) return s;
    s = String(s);
    if(!/[؀-ۿ۰-۹]/.test(s)) return s;
    const m0 = /^(\s*)([\s\S]*?)(\s*)$/.exec(s), core = m0[2];
    const done = v => m0[1] + locDigits(v) + m0[3];
    let v = I18N.exact.get(core); if(v!=null) return done(v);
    // templates: numbers and names are put back in their own place
    for(const t of I18N.tpl){
      const m = t.rx.exec(core); if(!m) continue;
      let out = t.v; t.idx.forEach((n,i)=>{ out = out.replace('{'+n+'}', I18N.exact.get(m[i+1].trim()) || m[i+1]); });
      return done(out);
    }
    // numbers in front of a known phrase ("۵ روز")
    const mn = /^([0-9۰-۹٠-٩.,:٫٪%+\-−\/ ]+)\s+(.+)$/.exec(core);
    if(mn && I18N.exact.has(mn[2])) return done(mn[1]+' '+I18N.exact.get(mn[2]));
    if(I18N.frag){ I18N.frag.lastIndex = 0; v = core.replace(I18N.frag, k => I18N.exact.get(k)); return done(v); }
    return done(core);
  }
  const TR_ATTRS = ['placeholder','title','aria-label'];
  function trSkip(el){ return !el || el.closest('.u,script,style,textarea,[data-notr]') || (el.isContentEditable); }
  function trTree(root){
    if(!I18N || !root) return;
    if(root.nodeType===3){ if(!trSkip(root.parentElement)){ const t = trText(root.nodeValue); if(t!==root.nodeValue) root.nodeValue = t; } return; }
    if(root.nodeType!==1 || trSkip(root)) return;
    const w = document.createTreeWalker(root, NodeFilter.SHOW_TEXT|NodeFilter.SHOW_ELEMENT, { acceptNode(n){
      if(n.nodeType===1) return n.matches('.u,script,style,textarea,[data-notr]') ? NodeFilter.FILTER_REJECT : NodeFilter.FILTER_SKIP;
      return NodeFilter.FILTER_ACCEPT; } });
    const els = [root, ...root.querySelectorAll('[placeholder],[title],[aria-label],input[type=button]')];
    for(const el of els){ if(trSkip(el) && el!==root) continue; for(const a of TR_ATTRS){ const v = el.getAttribute(a); if(v){ const t = trText(v); if(t!==v) el.setAttribute(a, t); } } }
    let n; const list = []; while((n = w.nextNode())) list.push(n);
    for(const t of list){ const x = trText(t.nodeValue); if(x!==t.nodeValue) t.nodeValue = x; }
  }
  function startTranslator(){
    if(!I18N) return;
    document.title = trText(document.title);
    trTree(document.body);
    new MutationObserver(muts=>{
      for(const m of muts){
        if(m.type==='characterData') trTree(m.target);
        else if(m.type==='attributes') { const v = m.target.getAttribute(m.attributeName); if(v && !trSkip(m.target)){ const t = trText(v); if(t!==v) m.target.setAttribute(m.attributeName, t); } }
        else m.addedNodes.forEach(trTree);
      }
    }).observe(document.body, { subtree:true, childList:true, characterData:true, attributes:true, attributeFilter:TR_ATTRS });
    for(const k of ['alert','confirm','prompt']){ const f = window[k]; if(typeof f==='function') window[k] = function(msg, ...rest){ return f.call(window, trText(msg), ...rest); }; }
  }
