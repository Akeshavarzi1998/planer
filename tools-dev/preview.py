import base64,re,sys
src,out=sys.argv[1],sys.argv[2]
h=open(src+'/index.html').read().replace('<script src="./capacitor-bridge.js"></script>','')
def inline(m):
    f=m.group(1); b=base64.b64encode(open(src+'/'+f,'rb').read()).decode()
    return "url('data:font/woff2;base64,"+b+"')"
h=re.sub(r"url\('(fonts/[^']+)'\)",inline,h)
open(out,'w').write(h)
