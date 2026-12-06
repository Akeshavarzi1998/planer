#!/bin/bash
# dumps Persian text left untranslated for language $1
L=$1
python3 /tmp/work/tools/preview.py /tmp/work/planner/app/src/main/assets /tmp/work/shots/base.html >/dev/null
sed "s/weekMode:'custom'}/weekMode:'all',lang:'$L'}/" /tmp/work/shots/seed4.js > /tmp/work/shots/seed_r.js
python3 - <<'PY'
s=open('/tmp/work/shots/base.html',encoding='utf-8').read()
js=r'''
const views=['day','week','month','year','report']; let out=new Set();
function collect(){ const w=document.createTreeWalker(document.body,NodeFilter.SHOW_TEXT|NodeFilter.SHOW_ELEMENT,{acceptNode(n){ if(n.nodeType===1) return n.matches('.u,script,style,textarea')?2:3; return 1;}});
 let n; while((n=w.nextNode())){ if(/[؀-ۿ]/.test(n.nodeValue)) out.add(n.nodeValue.trim()); }
 document.querySelectorAll('[placeholder],[title],[aria-label]').forEach(e=>['placeholder','title','aria-label'].forEach(a=>{const v=e.getAttribute(a); if(v&&/[؀-ۿ]/.test(v)&&!e.closest('.u')) out.add('@'+v);})); }
let i=0; function step(){ if(i<views.length){ document.querySelector('.tab[data-view='+views[i]+']').click(); i++; setTimeout(()=>{collect();step();},150); return; }
 document.querySelectorAll('.ovl').forEach(o=>{o.classList.add('show'); o.style.display='block';}); document.querySelectorAll('.accBody').forEach(b=>b.style.display='block');
 try{ document.getElementById('openPersonalizeBtn').click(); }catch(e){}
 setTimeout(()=>{ collect(); const p=document.createElement('pre'); p.id='RES'; p.textContent=[...out].join('\n'); document.body.appendChild(p); document.body.setAttribute('data-done','1'); },300); }
setTimeout(step,500);
'''
s=s.replace('<head>','<head><script>window.__noFrag=1;'+open('/tmp/work/shots/seed_r.js',encoding='utf-8').read()+'</script>',1)
s=s.replace('</body>','<script>'+js+'</script></body>',1)
open('/tmp/work/shots/res.html','w',encoding='utf-8').write(s)
PY
google-chrome --headless=new --no-sandbox --disable-gpu --virtual-time-budget=6000 --dump-dom file:///tmp/work/shots/res.html 2>/dev/null | python3 -c "
import sys,re,html
d=sys.stdin.read(); m=re.search(r'<pre id=\"RES\">(.*?)</pre>',d,re.S)
print(html.unescape(m.group(1)) if m else 'NO RESULT')"
