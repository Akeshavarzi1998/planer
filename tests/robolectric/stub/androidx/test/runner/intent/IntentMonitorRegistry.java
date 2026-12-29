package androidx.test.runner.intent;
import android.app.*;import android.os.*;import android.content.*;import android.view.*;import java.util.*;

public final class IntentMonitorRegistry{private static IntentMonitor m;public static IntentMonitor getInstance(){return m;}public static void registerInstance(IntentMonitor x){m=x;}}
