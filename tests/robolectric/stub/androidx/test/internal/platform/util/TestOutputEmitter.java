package androidx.test.internal.platform.util;
import android.app.*;import android.os.*;import android.content.*;import android.view.*;import java.util.*;

public interface TestOutputEmitter{void sendInstrumentationStatus(int c,Bundle b);boolean captureWindowHierarchy(String s);boolean takeScreenshot(String s);void addOutputProperties(Map<String,java.io.Serializable> m);}
