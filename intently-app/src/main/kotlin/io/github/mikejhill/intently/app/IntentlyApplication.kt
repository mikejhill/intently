package io.github.mikejhill.activityworkbench.app

import android.app.Application
import android.util.Log
import io.github.mikejhill.activityworkbench.platform.packages.PackageChangeMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Builds the [AppContainer], refreshes the index on start and keeps it current while running. */
class WorkbenchApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        scope.launch {
            val summary = container.refreshIndex()
            Log.i(TAG, "Index refreshed: $summary")
        }
        PackageChangeMonitor(this) { packageName ->
            scope.launch { container.refreshIndex.refreshPackage(packageName) }
        }.start()
    }

    private companion object {
        const val TAG = "Workbench"
    }
}

/** The [AppContainer] of this process. */
val android.content.Context.container: AppContainer
    get() = (applicationContext as WorkbenchApplication).container
