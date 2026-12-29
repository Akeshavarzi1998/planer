package androidx.test.espresso;
import android.app.*;import android.os.*;import android.content.*;import android.view.*;import java.util.*;

public interface IdlingResource{String getName();boolean isIdleNow();void registerIdleTransitionCallback(ResourceCallback c);interface ResourceCallback{void onTransitionToIdle();}}
