package com.local.persianplanner;
import org.junit.*;import org.junit.runner.*;import static org.junit.Assert.*;import org.robolectric.*;import org.robolectric.annotation.*;import org.robolectric.shadows.*;
import android.app.*;import android.widget.*;import android.content.*;import android.os.*;import org.json.*;import java.util.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk=34)
public class Behave{
 Context c; NotificationManager nm; long now;
 @Before public void b(){ c=RuntimeEnvironment.getApplication(); nm=(NotificationManager)c.getSystemService("notification"); now=System.currentTimeMillis(); }
 void data(String l)throws Exception{ WidgetStore.saveData(c,Shots.read("/root/robo/data/"+l+".json")); }
 String day(int i){Calendar k=Calendar.getInstance();k.add(5,i);return WidgetStore.iso(k);}
 void toggle(String ref,boolean done,String act){ Intent i=new Intent(c,WidgetActionReceiver.class).setAction(WidgetActionReceiver.ACTION_TOGGLE).putExtra(WidgetActionReceiver.EXTRA_REF,ref).putExtra("done",done); if(act!=null)i.putExtra(WidgetActionReceiver.EXTRA_ACT,act); new WidgetActionReceiver().onReceive(c,i);}
 Notification only(){ Notification[] a=Shadows.shadowOf(nm).getAllNotifications().toArray(new Notification[0]); return a.length==0?null:a[a.length-1]; }
 String title(Notification n){return String.valueOf(n.extras.getCharSequence("android.title"));}
 String text(Notification n){return String.valueOf(n.extras.getCharSequence("android.text"));}
 Intent act(Notification n,String part){ for(Notification.Action a:n.actions) if(String.valueOf(a.title).contains(part)) return Shadows.shadowOf(a.actionIntent).getSavedIntent(); return null; }
 @Test public void overdueTickMove()throws Exception{ data("fa"); JSONArray o=WidgetStore.overdue(c); assertEquals(2,o.length());
  String r0=o.getJSONObject(0).getString("ref"), r1=o.getJSONObject(1).getString("ref"); int n=WidgetStore.todayItems(c).length();
  toggle(r0,true,null); assertEquals(1,WidgetStore.overdue(c).length());
  toggle(r1,false,"move"); assertEquals(0,WidgetStore.overdue(c).length()); JSONArray t=WidgetStore.todayItems(c); assertEquals(n+1,t.length());
  System.out.println("moved: "+t.getJSONObject(n));
  toggle(t.getJSONObject(n).getString("ref"),true,null); t=WidgetStore.todayItems(c); assertTrue(t.getJSONObject(n).getBoolean("done"));
  System.out.println("pending: "+WidgetStore.takePending(c)); assertEquals("[]",WidgetStore.pending(c).toString()); }
 RemoteViewsService.RemoteViewsFactory rows(){ RemoteViewsService.RemoteViewsFactory f=Robolectric.setupService(PlannerWidgetService.class).onGetViewFactory(new Intent()); f.onDataSetChanged(); return f; }
 android.view.View row(int i){ return rows().getViewAt(i).apply(c,new android.widget.LinearLayout(c)); }
 @Test public void lateFolded()throws Exception{ data("fa"); int n=rows().getCount(); assertFalse(WidgetActionReceiver.lateOpen(c)); assertNotNull(row(0).findViewById(Res.id(c,"section_arrow")));
  toggle(null,false,"fold"); assertTrue(WidgetActionReceiver.lateOpen(c)); assertEquals(n+2,rows().getCount());
  for(String b:new String[]{"od_done_box","od_move_box","od_pick_box"}) assertNotNull(row(1).findViewById(Res.id(c,b)));
  toggle(null,false,"fold"); assertEquals(n,rows().getCount());
  SysConfig.merge(c,new JSONObject().put("widgetLateOpen",day(-1))); assertFalse(WidgetActionReceiver.lateOpen(c)); assertEquals(n,rows().getCount()); }
 @Test public void lateTaps()throws Exception{ data("fa"); String ref=WidgetStore.overdue(c).getJSONObject(1).getString("ref");
  Intent when=new Intent(c,WidgetTapActivity.class).setAction(WidgetActionReceiver.ACTION_TOGGLE).putExtra("ref",ref).putExtra("act","when"); Activity a=Robolectric.buildActivity(WidgetTapActivity.class,when).create().get(); assertTrue(a.isFinishing());
  Intent s=Shadows.shadowOf(a).getNextStartedActivity(); assertEquals("when:"+ref,s.getStringExtra("plannerAction")); assertEquals(MainActivity.class.getName(),s.getComponent().getClassName()); assertEquals(2,WidgetStore.overdue(c).length());
  a=Robolectric.buildActivity(WidgetTapActivity.class,new Intent(when).putExtra("act","none")).create().get(); assertTrue(a.isFinishing()); assertEquals("[]",WidgetStore.pending(c).toString());
  a=Robolectric.buildActivity(WidgetTapActivity.class,new Intent(c,WidgetTapActivity.class).putExtra("ref",ref).putExtra("done",true)).create().get(); assertTrue(a.isFinishing()); assertEquals(1,WidgetStore.overdue(c).length()); }
 @Test public void overdueFromMirror()throws Exception{ JSONObject d=new JSONObject(Shots.read("/root/robo/data/fa.json")); d.put("iso",day(-3)); d.put("overdue",new JSONArray());
  JSONArray days=d.getJSONArray("days"); for(int i=0;i<days.length();i++){JSONObject x=days.getJSONObject(i); String s=x.getString("iso"); if(s.equals(day(-2))||s.equals(day(-1))) x.getJSONArray("items").put(new JSONObject().put("ref","r|z|"+s).put("text","تکراری")).put(new JSONObject().put("ref","t|"+s+"|1").put("text","تک")).put(new JSONObject().put("ref","r|pt|"+s).put("text","اذان").put("pt",true));}
  WidgetStore.saveData(c,d.toString()); JSONArray o=WidgetStore.overdue(c); int rec=0,one=0; for(int i=0;i<o.length();i++){ String r=o.getJSONObject(i).getString("ref"); if(r.startsWith("r|z|")){rec++; assertTrue(r.endsWith(day(-1)));} if(r.startsWith("t|"))one++; assertFalse(r.startsWith("r|pt")); } assertEquals(1,rec); assertEquals(2,one); }
 @Test public void water()throws Exception{ data("en"); Intent w=new Intent(c,WidgetActionReceiver.class).setAction(WidgetActionReceiver.ACTION_WATER);
  for(int i=0;i<3;i++) new WidgetActionReceiver().onReceive(c,w.putExtra("n",1)); assertEquals(6,WidgetStore.water(c)); for(int i=0;i<9;i++) new WidgetActionReceiver().onReceive(c,w.putExtra("n",-1)); assertEquals(0,WidgetStore.water(c)); System.out.println(WidgetStore.takePending(c)); }
 @Test public void goalTick()throws Exception{ data("en"); assertFalse(WidgetStore.goal(c).getBoolean("d")); toggle("g|"+day(0),true,null); assertTrue(WidgetStore.goal(c).getBoolean("d")); }
 NotificationStore.Record rec(String ref,int id,String extra){ NotificationActionReceiver.rememberRef(c,id,ref); return new NotificationStore.Record(id,"⏰ گزارش","10:00",NotificationPublisher.DEFAULT_CHANNEL_ID,"default",now,extra);}
 @Test public void plainReminder()throws Exception{ NotificationStore.Record r=rec("u|x",5,""); NotificationPublisher.publish(c,r); Notification n=only(); assertEquals("⏰ گزارش",title(n)); assertEquals(2,n.actions.length); assertEquals(NotificationPublisher.DEFAULT_CHANNEL_ID,n.getChannelId()); }
 @Test public void ringLifecycle()throws Exception{ SysConfig.merge(c,new JSONObject().put("lang","en")); String ref="t|2026-1-1-10-0"; int id=WidgetStore.reminderId(ref);
  NotificationStore.Record r=rec(ref,id,"{\"end\":"+(now+3600000)+",\"kind\":\"task\",\"secs\":30,\"vib\":3}"); NotificationPublisher.publish(c,r);
  Intent s=Shadows.shadowOf((Application)c).getNextStartedService(); assertNotNull(s); assertEquals(RingService.class.getName(),s.getComponent().getClassName());
  org.robolectric.android.controller.ServiceController<RingService> sc=Robolectric.buildService(RingService.class,s).create().startCommand(0,1);
  ShadowService ss=Shadows.shadowOf(sc.get()); Notification n=ss.getLastForegroundNotification(); assertNotNull(n); StringBuilder a=new StringBuilder(); for(Notification.Action x:n.actions)a.append(x.title).append(" | "); System.out.println("ring actions: "+a+" ch="+n.getChannelId()); assertEquals(3,n.actions.length);
  assertFalse(ss.isStoppedBySelf()); Shadows.shadowOf(Looper.getMainLooper()).idleFor(29,java.util.concurrent.TimeUnit.SECONDS); assertFalse(ss.isStoppedBySelf()); Shadows.shadowOf(Looper.getMainLooper()).idleFor(3,java.util.concurrent.TimeUnit.SECONDS); assertTrue(ss.isStoppedBySelf()); assertFalse("reminder must stay",ss.getNotificationShouldRemoved());
  // start
  new NotificationActionReceiver().onReceive(c,act(n,"started")); assertTrue(ProgressFlow.refs(c).contains(ref)); Notification p=only(); System.out.println("progress: "+title(p)+" / "+text(p)); assertEquals("گزارش",title(p)); assertTrue((p.flags&Notification.FLAG_ONGOING_EVENT)!=0);
  AlarmManager am=(AlarmManager)c.getSystemService("alarm"); boolean end=false; for(ShadowAlarmManager.ScheduledAlarm x:Shadows.shadowOf(am).getScheduledAlarms()) if(Math.abs(x.getTriggerAtMs()-(now+3600000))<5) end=true; assertTrue("end alarm",end);
  new ProgressReceiver().onReceive(c,new Intent(ProgressReceiver.ACTION_END).putExtra("ref",ref)); Notification q=only(); System.out.println("question: "+title(q)+" / "+text(q)+" / "+q.actions[0].title+" / "+q.actions[1].title);
  new ProgressReceiver().onReceive(c,act(q,"Still")); p=only(); assertTrue((p.flags&Notification.FLAG_ONGOING_EVENT)!=0); new ProgressReceiver().onReceive(c,new Intent(ProgressReceiver.ACTION_END).putExtra("ref",ref)); assertTrue("asks once",(only().flags&Notification.FLAG_ONGOING_EVENT)!=0);
  new ProgressReceiver().onReceive(c,act(p,"✓")); assertTrue(ProgressFlow.refs(c).isEmpty()); assertEquals(0,Shadows.shadowOf(nm).size()); assertTrue(WidgetStore.pending(c).toString().contains(ref)); }
 @Test public void flowOffAndNoEnd()throws Exception{ SysConfig.merge(c,new JSONObject().put("flow",false)); NotificationPublisher.publish(c,rec("u|a",9,"{\"end\":"+(now+99999)+",\"vib\":1}")); Notification n=only(); assertNull(act(n,"شروع")); assertEquals(NotificationPublisher.RING_CHANNEL,n.getChannelId()); SysConfig.merge(c,new JSONObject().put("flow",true)); NotificationPublisher.publish(c,rec("u|a",10,"{\"vib\":1}")); assertNull(act(only(),"شروع")); }
 @Test public void snoozeSurvivesReschedule()throws Exception{ NotificationPublisher.publish(c,rec("u|s",11,"{\"secs\":0,\"vib\":2}")); new NotificationActionReceiver().onReceive(c,act(only(),"۱۰")); assertEquals(0,NotificationStore.pendingJson(c).getJSONArray("notifications").length()); assertEquals(1,NotificationStore.all(c).size()); long t=NotificationStore.all(c).get(0).triggerAt-System.currentTimeMillis(); assertTrue(t>590000&&t<=600000); }
 @Test public void bootRestore()throws Exception{ ProgressFlow.start(c,"u|b","کار",now+100000); nm.cancelAll(); new BootReceiver().onReceive(c,new Intent()); assertEquals(1,Shadows.shadowOf(nm).size()); }
 @Test public void bootAfterEndAsks()throws Exception{ ProgressFlow.start(c,"u|b","کار",now-1000); nm.cancelAll(); new BootReceiver().onReceive(c,new Intent()); System.out.println("boot q: "+title(only())); assertTrue(title(only()).contains("تمام")); }
 @Test public void plural(){ String[] a={"1 task","2 tasks","5 tasks"}; int[] n={1,2,5,11,21,22,25}; assertEquals("1 task",T.in("en","{0} کار",1)); assertEquals("5 tasks",T.in("en","{0} کار",5)); String[] ru={"1 задача","2 задачи","5 задач","11 задач","21 задача","22 задачи","25 задач"}; for(int i=0;i<n.length;i++) assertEquals(ru[i],T.in("ru","{0} کار",n[i])); assertEquals("۵ کار",T.in("fa","{0} کار",5)); }
 @Test @Config(sdk=34) public void corrupted()throws Exception{ c.getSharedPreferences("planner_widget",0).edit().putString("data","{oops").putString("pending","x").commit(); PlannerWidgetProvider.refreshAll(c); assertEquals(0,WidgetStore.overdue(c).length()); SysConfig.merge(c,new JSONObject().put("cw","{bad")); PlannerWidgetProvider.refreshAll(c);
  org.robolectric.android.controller.ServiceController<RingService> sc=Robolectric.buildService(RingService.class,new Intent()).create().startCommand(0,1); assertTrue(Shadows.shadowOf(sc.get()).isStoppedBySelf()); }
}
