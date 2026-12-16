package io.github.mikejhill.activityworkbench.feature.common

import android.content.pm.PackageManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The launcher icon of [packageName], loaded off the main thread, or a generic Android icon. */
@Composable
public fun AppIcon(
    packageName: String?,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(null, packageName) {
        value =
            packageName?.let { pkg ->
                withContext(Dispatchers.IO) {
                    try {
                        context.packageManager
                            .getApplicationIcon(pkg)
                            .toBitmap(ICON_PX, ICON_PX)
                            .asImageBitmap()
                    } catch (e: PackageManager.NameNotFoundException) {
                        android.util.Log.d("AppIcon", "No icon for $pkg", e)
                        null
                    }
                }
            }
    }
    val current = bitmap
    if (current != null) {
        Image(bitmap = current, contentDescription = null, modifier = modifier.size(size))
    } else {
        Icon(Icons.Filled.Build, contentDescription = null, modifier = modifier.size(size))
    }
}

private const val ICON_PX = 108
