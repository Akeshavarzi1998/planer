package androidx.test.runner.intent;
import android.app.*;import android.os.*;import android.content.*;import android.view.*;import java.util.*;

public final class IntentStubberRegistry{private static IntentStubber m;public static boolean isLoaded(){return m!=null;}public static IntentStubber getInstance(){return m;}}
