#!/bin/bash
# usage: shot.sh name "js to run after load" [height]
name=$1; js=$2; h=${3:-1500}
python3 /tmp/work/tools/preview.py /tmp/work/planner/app/src/main/assets /tmp/work/shots/base.html >/dev/null
python3 - "$js" <<'PY'
import sys
s=open('/tmp/work/shots/base.html',encoding='utf-8').read()
inj='<script>window.addEventListener("load",()=>setTimeout(()=>{try{'+sys.argv[1]+'}catch(e){document.title="ERR "+e}},400));</script></body>'
s=s.replace('</body>',inj,1) if s.count('</body>') else s+inj
import os
if os.environ.get('SEED'):
    s=s.replace('<head>','<head><script>'+open(os.environ['SEED'],encoding='utf-8').read()+'</script>',1)
open('/tmp/work/shots/run.html','w',encoding='utf-8').write(s)
PY
google-chrome --headless=new --no-sandbox --disable-gpu --hide-scrollbars --window-size=420,$h --virtual-time-budget=3000 --screenshot=/tmp/work/shots/$name.png file:///tmp/work/shots/run.html 2>/dev/null
echo /tmp/work/shots/$name.png
