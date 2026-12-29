package androidx.test.espresso;
import android.app.*;import android.os.*;import android.content.*;import android.view.*;import java.util.*;

public final class IdlingRegistry{private static final IdlingRegistry I=new IdlingRegistry();public static IdlingRegistry getInstance(){return I;}public Collection<IdlingResource> getResources(){return new ArrayList<>();}public Collection<Looper> getLoopers(){return new ArrayList<>();}}
