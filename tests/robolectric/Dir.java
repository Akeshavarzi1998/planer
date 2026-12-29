package com.local.persianplanner;
import org.junit.*;import org.junit.runner.*;import org.robolectric.*;import org.robolectric.annotation.*;import org.robolectric.shadows.*;
import android.appwidget.*;import android.content.*;import android.graphics.*;import android.view.*;import android.widget.*;
@RunWith(RobolectricTestRunner.class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
public class Dir{
 // the header exactly as a launcher shows it: the widget's own root, inside the launcher's own (phone language) direction
 void go(String phone)throws Exception{ Context c=RuntimeEnvironment.getApplication(); Shots s=new Shots(); s.c=c;
  for(String l:new String[]{"fa","en","ru","ar"}){ SysConfig.merge(c,new org.json.JSONObject().put("lang",l)); WidgetStore.saveData(c,Shots.read("/root/robo/data/"+l+".json"));
   View v=s.widget(PlannerWidgetProvider.class,"widget_planner"); if(v.getParent()!=null)((ViewGroup)v.getParent()).removeView(v); FrameLayout f=new FrameLayout(c); f.setLayoutDirection(phone.equals("fa")?1:0); f.addView(v,new FrameLayout.LayoutParams(-1,-1));
   s.save(s.draw(f,330,120),"dir-"+phone+"-"+l+"-"+android.os.Build.VERSION.SDK_INT);
   int[] x=new int[5]; int i=0; for(String n:new String[]{"widget_prev","widget_title","widget_next","widget_open","widget_gear"}){ View w=v.findViewById(Res.id(c,n)); int[] p=new int[2]; int q=0; for(View z=w;z!=f;z=(View)z.getParent())q+=z.getLeft(); x[i++]=q; }
   boolean rtl=l.equals("fa")||l.equals("ar"); System.out.println("DIR phone="+phone+" app="+l+" sdk="+android.os.Build.VERSION.SDK_INT+" prev,title,next,plus,gear="+java.util.Arrays.toString(x)+" "+((rtl?(x[0]>x[1]&&x[1]>x[2]&&x[2]>x[3]&&x[3]>x[4]):(x[0]<x[1]&&x[1]<x[2]&&x[2]<x[3]&&x[3]<x[4]))?"right":"WRONG")); } }
 @Test @Config(sdk=34,qualifiers="fa-ldrtl-w411dp-h800dp-xhdpi") public void fa()throws Exception{go("fa");}
 @Test @Config(sdk=34,qualifiers="en-ldltr-w411dp-h800dp-xhdpi") public void en()throws Exception{go("en");}
}
