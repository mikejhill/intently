// The app declares QUERY_ALL_PACKAGES: it exists to list and launch every installed app.
@file:SuppressLint("QueryPermissionsNeeded")

package io.github.mikejhill.activityworkbench.platform.packages

import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build

/** PackageManager calls with the API 33 flag classes where available and the int overloads before. */
internal object PackageManagerCompat {
    fun installedPackages(
        pm: PackageManager,
        flags: Long,
    ): List<PackageInfo> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(flags))
        } else {
            @Suppress("DEPRECATION") // The only overload before API 33.
            pm.getInstalledPackages(flags.toInt())
        }

    fun packageInfo(
        pm: PackageManager,
        packageName: String,
        flags: Long,
    ): PackageInfo =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(flags))
        } else {
            @Suppress("DEPRECATION") // The only overload before API 33.
            pm.getPackageInfo(packageName, flags.toInt())
        }

    fun queryActivities(
        pm: PackageManager,
        intent: Intent,
        flags: Long,
    ): List<ResolveInfo> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(flags))
        } else {
            @Suppress("DEPRECATION") // The only overload before API 33.
            pm.queryIntentActivities(intent, flags.toInt())
        }

    fun queryServices(
        pm: PackageManager,
        intent: Intent,
        flags: Long,
    ): List<ResolveInfo> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentServices(intent, PackageManager.ResolveInfoFlags.of(flags))
        } else {
            @Suppress("DEPRECATION") // The only overload before API 33.
            pm.queryIntentServices(intent, flags.toInt())
        }

    fun queryReceivers(
        pm: PackageManager,
        intent: Intent,
        flags: Long,
    ): List<ResolveInfo> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryBroadcastReceivers(intent, PackageManager.ResolveInfoFlags.of(flags))
        } else {
            @Suppress("DEPRECATION") // The only overload before API 33.
            pm.queryBroadcastReceivers(intent, flags.toInt())
        }
}
