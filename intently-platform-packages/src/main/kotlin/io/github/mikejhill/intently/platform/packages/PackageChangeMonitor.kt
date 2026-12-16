package io.github.mikejhill.activityworkbench.platform.packages

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat

/**
 * Reports packages added, replaced, changed or removed while the app process runs. Changes made
 * while it was not running are picked up by the next full refresh, which compares package stamps.
 */
public class PackageChangeMonitor(
    private val context: Context,
    private val onChanged: (packageName: String) -> Unit,
) {
    private val receiver =
        object : BroadcastReceiver() {
            override fun onReceive(
                context: Context,
                intent: Intent,
            ) {
                val packageName = intent.data?.schemeSpecificPart ?: return
                // A removal that is part of an update is followed by ACTION_PACKAGE_ADDED/REPLACED.
                if (intent.action == Intent.ACTION_PACKAGE_REMOVED &&
                    intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)
                ) {
                    return
                }
                onChanged(packageName)
            }
        }

    /** Starts listening. Call once, from the Application. */
    public fun start() {
        val filter =
            IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_ADDED)
                addAction(Intent.ACTION_PACKAGE_REPLACED)
                addAction(Intent.ACTION_PACKAGE_CHANGED)
                addAction(Intent.ACTION_PACKAGE_REMOVED)
                addDataScheme("package")
            }
        // Package broadcasts come from the system, so the receiver need not be exported.
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }
}
