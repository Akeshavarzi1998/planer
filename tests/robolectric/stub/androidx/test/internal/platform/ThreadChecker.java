package androidx.test.internal.platform;
import android.app.*;import android.os.*;import android.content.*;import android.view.*;import java.util.*;

public interface ThreadChecker{void checkMainThread();void checkNotMainThread();}
