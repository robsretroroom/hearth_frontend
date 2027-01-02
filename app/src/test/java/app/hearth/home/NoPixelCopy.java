package app.hearth.home;

import org.robolectric.annotation.Implementation;
import org.robolectric.annotation.Implements;

/** Robolectric takes a copy of the screen by drawing it at once, in the middle of Compose's own work. Here it is never taken: only how often it is asked for counts. */
@Implements(android.view.PixelCopy.class)
public class NoPixelCopy {
    @Implementation
    protected static void request(android.view.Window source, android.graphics.Bitmap dest, android.view.PixelCopy.OnPixelCopyFinishedListener listener, android.os.Handler handler) { }
}
