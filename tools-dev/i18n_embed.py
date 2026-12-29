import glob,os
root=os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
f=root+'/app/src/main/assets/index.html'
s=open(f,encoding='utf8').read()
tsv='\n'.join(open(p,encoding='utf8').read().strip('\n') for p in sorted(glob.glob(root+'/i18n/t[0-9]*.tsv')))
tsv=tsv.replace('\\','\\\\').replace('`','\\`').replace('${','\\${')
a=s.index('const I18N_TSV = `')+len('const I18N_TSV = `'); b=s.index('`;\n',a)
s=s[:a]+tsv+s[b:]
open(f,'w',encoding='utf8').write(s); print('lines',tsv.count('\n')+1)
