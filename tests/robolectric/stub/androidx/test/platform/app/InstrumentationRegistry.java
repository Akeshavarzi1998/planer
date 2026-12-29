package androidx.test.platform.app;
import android.app.*;import android.os.*;import android.content.*;import android.view.*;import java.util.*;

public final class InstrumentationRegistry{private static Instrumentation i;private static Bundle b=new Bundle();public static void registerInstance(Instrumentation x,Bundle a){i=x;b=a;}public static Instrumentation getInstrumentation(){return i;}public static Bundle getArguments(){return b;}}
