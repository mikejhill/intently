package io.github.mikejhill.intently.app

import android.content.Context
import android.os.Build
import io.github.mikejhill.intently.core.application.DeviceProfile
import io.github.mikejhill.intently.core.application.LaunchIntent
import io.github.mikejhill.intently.core.application.RefreshIndex
import io.github.mikejhill.intently.core.application.SearchComponents
import io.github.mikejhill.intently.data.storage.IntentlyDatabase
import io.github.mikejhill.intently.data.storage.RoomComponentIndex
import io.github.mikejhill.intently.data.storage.RoomLaunchHistory
import io.github.mikejhill.intently.data.storage.RoomSavedLaunchStore
import io.github.mikejhill.intently.platform.launcher.ActivityHost
import io.github.mikejhill.intently.platform.launcher.AndroidIntentLauncher
import io.github.mikejhill.intently.platform.packages.PackageManagerScanner
import io.github.mikejhill.intently.platform.shortcuts.AndroidShortcutPublisher
import java.time.Clock

/** The object graph: every adapter and use case, built once per process. */
class AppContainer(
    context: Context,
) {
    val clock: Clock = Clock.systemUTC()
    private val database = IntentlyDatabase.open(context)
    val index = RoomComponentIndex(database)
    val saved = RoomSavedLaunchStore(database)
    val history = RoomLaunchHistory(database)
    val activityHost = ActivityHost()
    val shortcuts = AndroidShortcutPublisher(context, R.mipmap.ic_launcher)
    val catalogue = AssetCatalogueSource(context)
    val refreshIndex = RefreshIndex(PackageManagerScanner(context), index)
    val launchIntent = LaunchIntent(AndroidIntentLauncher(context, activityHost), history, saved, clock)
    val search = SearchComponents(index, catalogue, DeviceProfile(Build.VERSION.SDK_INT, Build.MANUFACTURER))
}
