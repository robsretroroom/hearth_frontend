package app.hearth.home;

import org.robolectric.annotation.Implementation;
import org.robolectric.annotation.Implements;

/** Robolectric takes a copy of the screen by drawing it at once, in the middle of Compose's own work. Here the copies of the whole window are never taken: only how
 * often they are asked for counts. The tests' own pictures name a part of the window, and those are taken as always. */
@Implements(android.view.PixelCopy.class)
public class NoPixelCopy extends org.robolectric.shadows.ShadowPixelCopy {
    @Implementation
    protected static void request(android.view.Window source, android.graphics.Bitmap dest, android.view.PixelCopy.OnPixelCopyFinishedListener listener, android.os.Handler handler) { }
}
