package dynoapps.exchange_rates.screenshots

import android.content.res.Resources
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowManager
import android.view.inspector.WindowInspector
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziComposeCaptureOption
import org.robolectric.Shadows.shadowOf

/**
 * Gives dialogs the width they have on a phone. A dialog leaves its width to Android, which uses
 * `config_prefDialogWidth` (320 dp on phones) where the screen is wider. Robolectric doesn't, so
 * dialogs would fill the screen. Windows that set their own width, like the bottom sheet's, keep it.
 */
@OptIn(ExperimentalRoborazziApi::class)
object PlatformDialogWidth : RoborazziComposeCaptureOption {

    override fun beforeCapture() {
        WindowInspector.getGlobalWindowViews().forEach { root ->
            val params = root.layoutParams as? WindowManager.LayoutParams ?: return@forEach
            if (params.width != WRAP_CONTENT) return@forEach
            val resources = root.resources
            val id = Resources.getSystem().getIdentifier("config_prefDialogWidth", "dimen", "android")
            check(id != 0) { "Android no longer has config_prefDialogWidth" }
            params.width = minOf(resources.getDimensionPixelSize(id), resources.displayMetrics.widthPixels)
            root.context.getSystemService(WindowManager::class.java).updateViewLayout(root, params)
        }
        // Lay the resized dialogs out before the picture is taken.
        shadowOf(android.os.Looper.getMainLooper()).idle()
    }

    override fun afterCapture() = Unit
}
