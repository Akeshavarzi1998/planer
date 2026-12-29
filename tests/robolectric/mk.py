import json,datetime as d
# clock in tests: fixed by real now
now=d.datetime.now(); t=now.date(); iso=lambda x:x.isoformat()
txt={'fa':['جلسهٔ تیم','خرید نان و شیر','ورزش صبحگاهی','نوشتن گزارش پروژه','تماس با مادر','پرداخت قبض برق','مطالعهٔ کتاب'],'en':['Team meeting','Buy bread and milk','Morning workout','Write the project report','Call mum','Pay the power bill','Read a book'],
'ru':['Встреча команды','Купить хлеб и молоко','Утренняя тренировка','Написать отчёт','Позвонить маме','Оплатить счёт','Почитать книгу'],'ar':['اجتماع الفريق','شراء خبز وحليب','تمرين الصباح','كتابة التقرير','اتصال بأمي','دفع الفاتورة','قراءة كتاب']}
z={'fa':'۰۱۲۳۴۵۶۷۸۹','ar':'٠١٢٣٤٥٦٧٨٩'}
def hm(l,m): s='%d:%02d'%(m//60,m%60); return ''.join(z[l][int(c)] if c.isdigit() else c for c in s) if l in z else s
goal={'fa':'تمام کردن فصل ۳','en':'Finish chapter 3','ru':'Закончить главу 3','ar':'إنهاء الفصل ٣'}
city={'fa':'شیراز','en':'Shiraz','ru':'Шираз','ar':'شیراز'}
for l in txt:
    T=txt[l]; days=[]
    for i in range(-7,15):
        x=t+d.timedelta(i); s=iso(x); its=[]
        if i==0:
            for k,(a,b,dn) in enumerate([(540,600,True),(660,None,False),(1020,1140,False)]):
                its.append(dict(ref='t|%d-%02d-%02d-%d-%d'%(x.year,x.month,x.day,a//60,a%60),text=T[k],time=hm(l,a),end=hm(l,b) if b else '',min=a,done=dn,priority=3 if k==1 else 0,color=['#4C9F70','#C0662A','#4B4FA8'][k],sub=[{'t':T[4],'d':True,'i':'a'},{'t':T[5],'d':False,'i':'b'}] if k==2 else []))
            its.append(dict(ref='u|%s|q1'%s,text=T[6],time='',done=False,priority=0,color='#0E7C66',sub=[]))
        elif i>0 and i%3: its.append(dict(ref='u|%s|x%d'%(s,i),text=T[3],time='',done=False,priority=0,color='#0E7C66',sub=[]))
        days.append(dict(iso=s,label='X',items=its,pray=dict(fajr=342,sunrise=429,dhuhr=727,maghrib=1040,isha=1100),goal={'t':goal[l],'d':False} if i==0 else None,water=3 if i==0 else 0))
    od=[dict(ref='r|q9|%s'%iso(t-d.timedelta(3)),iso=iso(t-d.timedelta(3)),text=T[5],time='',done=False,priority=0,color='#0E7C66'),dict(ref='t|%s-10-30'%iso(t-d.timedelta(1)),iso=iso(t-d.timedelta(1)),text=T[3],time=hm(l,630),min=630,done=False,priority=0,color='#0E7C66')]
    c={iso(t+d.timedelta(i)):[ (i*7)%4,4,1 if i==5 else 0] for i in range(-28,30)}
    json.dump(dict(v=2,hidden=False,iso=iso(t),days=days,streak=6,overdue=od,city=city[l],waterGoal=8,counts=c),open('data/%s.json'%l,'w'),ensure_ascii=False)
