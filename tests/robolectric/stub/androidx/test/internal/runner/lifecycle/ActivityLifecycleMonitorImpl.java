package androidx.test.internal.runner.lifecycle;
import android.app.*;import android.os.*;import android.content.*;import android.view.*;import java.util.*;
import androidx.test.runner.lifecycle.*;
public final class ActivityLifecycleMonitorImpl implements ActivityLifecycleMonitor{public ActivityLifecycleMonitorImpl(){}public ActivityLifecycleMonitorImpl(boolean b){}public void addLifecycleCallback(ActivityLifecycleCallback c){}public void removeLifecycleCallback(ActivityLifecycleCallback c){}public Stage getLifecycleStageOf(Activity a){return Stage.DESTROYED;}public Collection<Activity> getActivitiesInStage(Stage s){return new ArrayList<>();}public void signalLifecycleChange(Stage s,Activity a){}}
