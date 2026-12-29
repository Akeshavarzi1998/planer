package androidx.test.internal.platform.content;
import android.app.*;import android.os.*;import android.content.*;import android.view.*;import java.util.*;

public interface PermissionGranter{void addPermissions(String... p);void requestPermissions();}
