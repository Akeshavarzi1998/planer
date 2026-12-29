package androidx.test.runner.lifecycle;
import android.app.*;import android.os.*;import android.content.*;import android.view.*;import java.util.*;

public final class ApplicationLifecycleMonitorRegistry{private static ApplicationLifecycleMonitor m;public static ApplicationLifecycleMonitor getInstance(){return m;}public static void registerInstance(ApplicationLifecycleMonitor x){m=x;}}
