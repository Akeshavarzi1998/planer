from PIL import Image; import sys,glob
for t in sys.argv[1:]:
    ims=[Image.open('/root/robo/out/%s-%s.png'%(k,t)).convert('RGBA') for k in 'list date progress glance week prayer water month custom'.split()]
    A=[ims[0],ims[3],ims[4],ims[5]]; B=[ims[7],ims[8]]; C=[ims[1],ims[2],ims[6]]
    cols=[A,B,C]; W=sum(max(i.width for i in x)+20 for x in cols); H=max(sum(i.height+16 for i in x) for x in cols)
    o=Image.new('RGBA',(W,H),(120,150,170,255)); x=10
    for q in cols:
        y=8
        for i in q: o.alpha_composite(i,(x,y)); y+=i.height+16
        x+=max(i.width for i in q)+20
    o.convert('RGB').save('/root/robo/out/_%s.png'%t); print(o.size)
