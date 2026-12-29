import org.junit.*;import org.junit.runner.*;import org.robolectric.*;import org.robolectric.annotation.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk=34) @GraphicsMode(GraphicsMode.Mode.NATIVE)
public class Smoke{ @Test public void a(){ System.out.println("OK "+RuntimeEnvironment.getApplication()+" "+android.os.Build.VERSION.SDK_INT);
 android.graphics.Bitmap b=android.graphics.Bitmap.createBitmap(20,20,android.graphics.Bitmap.Config.ARGB_8888); new android.graphics.Canvas(b).drawColor(0xffff0000); System.out.println(Integer.toHexString(b.getPixel(3,3)));} }
