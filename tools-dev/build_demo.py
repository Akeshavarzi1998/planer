import subprocess,sys
subprocess.run(['python3','/tmp/work/tools/preview.py','/tmp/work/planner/app/src/main/assets','/tmp/work/demo/base.html'],check=True,capture_output=True)
s=open('/tmp/work/demo/base.html',encoding='utf8').read()
seed=open('/tmp/work/demo/demo-seed.js',encoding='utf8').read()
s=s.replace('<head>','<head><script>'+seed+'</script>',1)
ban='<div data-notr style="position:fixed;bottom:10px;left:10px;z-index:200;font:12px Vazirmatn,Tahoma;background:rgba(30,40,30,.75);color:#fff;border-radius:999px;padding:6px 12px;pointer-events:none">نسخهٔ نمایشی • داده‌های ساختگی ۵ ماه استفاده</div></body>'
i=s.rindex('</body>'); s=s[:i]+ban+s[i+7:]
open(sys.argv[1],'w',encoding='utf8').write(s)
