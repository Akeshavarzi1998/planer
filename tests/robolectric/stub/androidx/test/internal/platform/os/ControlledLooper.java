package androidx.test.internal.platform.os;
import android.app.*;import android.os.*;import android.content.*;import android.view.*;import java.util.*;

public interface ControlledLooper{void drainMainThreadUntilIdle();void simulateWindowFocus(View v);}
