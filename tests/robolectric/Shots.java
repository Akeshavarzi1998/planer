package com.local.persianplanner;
import org.junit.*;import org.junit.runner.*;import org.robolectric.*;import org.robolectric.annotation.*;import org.robolectric.shadows.*;
import android.appwidget.*;import android.content.*;import android.graphics.*;import android.view.*;import android.widget.*;import java.io.*;import java.nio.file.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk=34,qualifiers="fa-w411dp-h800dp-xhdpi") @GraphicsMode(GraphicsMode.Mode.NATIVE)
public class Shots{
 Context c; int W=360;
 static String read(String f)throws Exception{return new String(Files.readAllBytes(Paths.get(f)),"UTF-8");}
 int px(int d){return Math.round(d*c.getResources().getDisplayMetrics().density);}
 Bitmap draw(View v,int w,int h){ v.setLayoutParams(new ViewGroup.LayoutParams(px(w),h<=0?-2:px(h))); v.measure(View.MeasureSpec.makeMeasureSpec(px(w),View.MeasureSpec.EXACTLY),h<=0?View.MeasureSpec.makeMeasureSpec(0,0):View.MeasureSpec.makeMeasureSpec(px(h),View.MeasureSpec.EXACTLY)); v.layout(0,0,v.getMeasuredWidth(),v.getMeasuredHeight());
  Bitmap b=Bitmap.createBitmap(v.getMeasuredWidth(),v.getMeasuredHeight(),Bitmap.Config.ARGB_8888); v.draw(new Canvas(b)); return b;}
 void save(Bitmap b,String n)throws Exception{ try(OutputStream o=new FileOutputStream("/root/robo/out/"+n+".png")){b.compress(Bitmap.CompressFormat.PNG,100,o);} }
 View widget(Class k,String layout){ AppWidgetManager m=AppWidgetManager.getInstance(c); ShadowAppWidgetManager s=Shadows.shadowOf(m); int id=s.createWidget(k,Res.layout(c,layout)); PlannerWidgetProvider.refreshAll(c); return s.getViewFor(id);}
 @Test public void all()throws Exception{ String tag=System.getProperty("tag","");
  c=RuntimeEnvironment.getApplication();
  for(String l:new String[]{"fa","en","ru","ar"}) for(String theme:new String[]{"light","dark"}){
   if(theme.equals("dark")&&!l.equals("fa")&&!l.equals("en")) continue;
   SysConfig.merge(c,new org.json.JSONObject().put("lang",l).put("widgetTheme",theme).put("ongoing",true).put("widgetLateOpen",Boolean.getBoolean("fold")?"":WidgetStore.todayIso()).put("widgetFont",System.getProperty("font","vazirmatn")).put("cw",System.getProperty("cw","{\"s\":[\"date\",\"goal\",\"next\",\"tasks\",\"overdue\",\"progress\",\"water\",\"prayer\",\"streak\"],\"bg\":\""+(theme.equals("dark")?"#203040":"#FFF3E0")+"\",\"op\":90,\"ac\":\"#C0662A\",\"tx\":\"auto\",\"sc\":1,\"n\":3}")));
   WidgetStore.saveData(c,read("/root/robo/data/"+l+".json"));
   WidgetStore.takePending(c);
   String t=l+"-"+theme;
   View v=widget(PlannerWidgetProvider.class,"widget_planner"); 
   RemoteViewsService.RemoteViewsFactory f=Robolectric.setupService(PlannerWidgetService.class).onGetViewFactory(new Intent()); f.onDataSetChanged();
   LinearLayout col=new LinearLayout(c); col.setOrientation(1); col.setBackgroundColor(theme.equals("dark")?0xff1F2420:-1);
   View head=v.findViewById(Res.id(c,"widget_header")); col.setLayoutDirection(T.rtl(c)?1:0); // the header leaves its root here, so its direction is set again
   ((ViewGroup)head.getParent()).removeView(head); col.addView(head,new LinearLayout.LayoutParams(-1,-2));
   for(int i=0;i<f.getCount();i++) col.addView(f.getViewAt(i).apply(c,col));
   save(draw(col,Integer.getInteger("lw",330),0),"list-"+t+tag);
   save(draw(widget(PlannerDateWidgetProvider.class,"widget_date"),150,150),"date-"+t);
   save(draw(widget(PlannerGlanceWidgetProvider.class,"widget_glance"),330,84),"glance-"+t);
   save(draw(widget(PlannerWeekWidgetProvider.class,"widget_week"),330,100),"week-"+t);
   save(draw(widget(PlannerProgressWidgetProvider.class,"widget_progress"),150,90),"progress-"+t);
   save(draw(widget(PlannerMonthWidgetProvider.class,"widget_month"),330,250),"month-"+t);
   save(draw(widget(PlannerPrayerWidgetProvider.class,"widget_prayer"),330,96),"prayer-"+t);
   save(draw(widget(PlannerWaterWidgetProvider.class,"widget_water"),220,76),"water-"+t);
   save(draw(widget(PlannerCustomWidgetProvider.class,"widget_custom"),330,400),"custom-"+t);
  } }
}
