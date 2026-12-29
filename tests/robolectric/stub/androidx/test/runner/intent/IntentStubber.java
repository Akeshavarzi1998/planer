package androidx.test.runner.intent;
import android.app.*;import android.os.*;import android.content.*;import android.view.*;import java.util.*;

public interface IntentStubber{Instrumentation.ActivityResult getActivityResultForIntent(Intent i);}
