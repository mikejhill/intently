package io.github.mikejhill.activityworkbench.platform.shortcuts

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Icon
import androidx.core.graphics.createBitmap
import io.github.mikejhill.activityworkbench.core.application.ShortcutPublisher
import io.github.mikejhill.activityworkbench.core.domain.SavedLaunch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Pins saved launches to the home screen through [ShortcutManager]; each opens the trampoline. */
public class AndroidShortcutPublisher(
    context: Context,
    private val fallbackIconRes: Int,
) : ShortcutPublisher {
    private val appContext = context.applicationContext
    private val shortcuts = appContext.getSystemService(ShortcutManager::class.java)

    override fun isSupported(): Boolean = shortcuts?.isRequestPinShortcutSupported == true

    override suspend fun requestPin(launch: SavedLaunch): Boolean {
        if (!isSupported()) return false
        val icon = withContext(Dispatchers.IO) { icon(launch.iconPackage) }
        val intent =
            Intent(TrampolineContract.ACTION_LAUNCH)
                .setComponent(ComponentName(appContext.packageName, TrampolineContract.TRAMPOLINE_CLASS))
                .putExtra(TrampolineContract.EXTRA_SAVED_LAUNCH_ID, launch.id)
        val info =
            ShortcutInfo
                .Builder(appContext, "saved-${launch.id}")
                .setShortLabel(launch.name.take(SHORT_LABEL_LIMIT))
                .setLongLabel(launch.name.take(LONG_LABEL_LIMIT))
                .setIcon(icon)
                .setIntent(intent)
                .build()
        return shortcuts.requestPinShortcut(info, null)
    }

    private fun icon(iconPackage: String?): Icon {
        val drawable =
            iconPackage?.let {
                try {
                    appContext.packageManager.getApplicationIcon(it)
                } catch (e: PackageManager.NameNotFoundException) {
                    android.util.Log.d("ShortcutPublisher", "No icon for $it", e)
                    null
                }
            } ?: return Icon.createWithResource(appContext, fallbackIconRes)
        val size = maxOf(drawable.intrinsicWidth, drawable.intrinsicHeight, MIN_ICON_PX).coerceAtMost(MAX_ICON_PX)
        val bitmap: Bitmap = createBitmap(size, size)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(Canvas(bitmap))
        return Icon.createWithBitmap(bitmap)
    }

    private companion object {
        const val SHORT_LABEL_LIMIT = 25
        const val LONG_LABEL_LIMIT = 50
        const val MIN_ICON_PX = 96
        const val MAX_ICON_PX = 256
    }
}
