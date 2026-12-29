package androidx.test.runner.lifecycle;
import android.app.*;import android.os.*;import android.content.*;import android.view.*;import java.util.*;

public final class ActivityLifecycleMonitorRegistry{private static ActivityLifecycleMonitor m;public static ActivityLifecycleMonitor getInstance(){return m;}public static void registerInstance(ActivityLifecycleMonitor x){m=x;}}
