package io.github.mikejhill.activityworkbench.platform.packages

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.ComponentInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.util.Log
import io.github.mikejhill.activityworkbench.core.application.PackageScanner
import io.github.mikejhill.activityworkbench.core.domain.AppComponent
import io.github.mikejhill.activityworkbench.core.domain.AppPackage
import io.github.mikejhill.activityworkbench.core.domain.ComponentKind
import io.github.mikejhill.activityworkbench.core.domain.IndexedPackage
import io.github.mikejhill.activityworkbench.core.domain.PackageStamp
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest

/** [PackageScanner] over [PackageManager]. Needs QUERY_ALL_PACKAGES to see every app. */
public class PackageManagerScanner(
    context: Context,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : PackageScanner {
    private val pm: PackageManager = context.packageManager

    override suspend fun stamps(): List<PackageStamp> =
        withContext(dispatcher) {
            PackageManagerCompat.installedPackages(pm, 0).map {
                PackageStamp(it.packageName, it.longVersionCode, it.lastUpdateTime)
            }
        }

    override suspend fun scan(packageNames: List<String>): List<IndexedPackage> =
        withContext(dispatcher) {
            // Many packages: probe once across the device. Few: probe each package, which is cheaper.
            val globalProbe = packageNames.size > PER_PACKAGE_PROBE_LIMIT
            val actions = if (globalProbe) probeActions(packageName = null) else emptyMap()
            val launchers = if (globalProbe) launcherEntries(packageName = null) else emptySet()
            packageNames.mapNotNull { name ->
                runCatching {
                    val info = packageInfo(name) ?: return@runCatching null
                    val pkgActions = if (globalProbe) actions else probeActions(name)
                    val pkgLaunchers = if (globalProbe) launchers else launcherEntries(name)
                    toIndexed(info, pkgActions, pkgLaunchers)
                }.onFailure { Log.w(TAG, "Skipping $name", it) }.getOrNull()
            }
        }

    /** The package with every component, or null when it is not installed. */
    private fun packageInfo(packageName: String): PackageInfo? {
        val base =
            PackageManager.GET_PERMISSIONS.toLong() or PackageManager.GET_SIGNING_CERTIFICATES.toLong() or
                PackageManager.MATCH_DISABLED_COMPONENTS.toLong()
        return try {
            PackageManagerCompat.packageInfo(pm, packageName, base or ALL_COMPONENTS)
        } catch (e: PackageManager.NameNotFoundException) {
            Log.d(TAG, "$packageName is not installed", e)
            null
        } catch (
            @Suppress("TooGenericExceptionCaught") e: RuntimeException,
        ) {
            // Very large manifests overflow the binder buffer; fetch each component kind separately.
            Log.d(TAG, "Fetching $packageName in parts", e)
            fetchInParts(packageName, base)
        }
    }

    private fun fetchInParts(
        packageName: String,
        base: Long,
    ): PackageInfo {
        val info = PackageManagerCompat.packageInfo(pm, packageName, base)
        info.activities = PackageManagerCompat.packageInfo(pm, packageName, GET_ACTIVITIES or MATCH_DISABLED).activities
        info.services = PackageManagerCompat.packageInfo(pm, packageName, GET_SERVICES or MATCH_DISABLED).services
        info.receivers = PackageManagerCompat.packageInfo(pm, packageName, GET_RECEIVERS or MATCH_DISABLED).receivers
        info.providers = PackageManagerCompat.packageInfo(pm, packageName, GET_PROVIDERS or MATCH_DISABLED).providers
        return info
    }

    private fun toIndexed(
        info: PackageInfo,
        actions: Map<ComponentKey, List<String>>,
        launchers: Set<String>,
    ): IndexedPackage {
        val app = info.applicationInfo
        val appLabel = app?.loadLabel(pm)?.toString() ?: info.packageName
        val isSystem = app != null && app.flags and ApplicationInfo.FLAG_SYSTEM != 0

        fun component(
            ci: ComponentInfo,
            kind: ComponentKind,
            permission: String?,
            authority: String? = null,
        ) = AppComponent(
            packageName = info.packageName,
            className = ci.name,
            kind = kind,
            label = ownLabel(ci),
            appLabel = appLabel,
            exported = ci.exported,
            enabled = ci.enabled,
            permission = permission,
            authority = authority,
            isLauncherEntry = kind == ComponentKind.ACTIVITY && ci.name in launchers,
            actions = actions[ComponentKey(kind, info.packageName, ci.name)].orEmpty(),
            isSystemApp = isSystem,
        )
        val components =
            info.activities.orEmpty().map { component(it, ComponentKind.ACTIVITY, it.permission) } +
                info.services.orEmpty().map { component(it, ComponentKind.SERVICE, it.permission) } +
                info.receivers.orEmpty().map { component(it, ComponentKind.RECEIVER, it.permission) } +
                info.providers.orEmpty().map {
                    component(it, ComponentKind.PROVIDER, it.readPermission ?: it.writePermission, it.authority)
                }
        return IndexedPackage(
            app =
                AppPackage(
                    packageName = info.packageName,
                    label = appLabel,
                    versionName = info.versionName,
                    versionCode = info.longVersionCode,
                    minSdk = app?.minSdkVersion ?: 0,
                    targetSdk = app?.targetSdkVersion ?: 0,
                    installerPackage = installer(info.packageName),
                    signingSha256 = signingDigests(info),
                    requestedPermissions = info.requestedPermissions?.toList().orEmpty(),
                    isSystem = isSystem,
                    enabled = app?.enabled ?: true,
                    firstInstallTime = info.firstInstallTime,
                    lastUpdateTime = info.lastUpdateTime,
                ),
            components = components.distinctBy { Triple(it.kind, it.packageName, it.className) },
        )
    }

    /** The component's own label; null when it only inherits the app's. */
    private fun ownLabel(ci: ComponentInfo): String? =
        if (ci.labelRes != 0 || ci.nonLocalizedLabel != null) {
            runCatching { ci.loadLabel(pm).toString() }.getOrNull()
        } else {
            null
        }

    private fun installer(packageName: String): String? =
        runCatching { pm.getInstallSourceInfo(packageName).installingPackageName }.getOrNull()

    private fun signingDigests(info: PackageInfo): List<String> {
        val signing = info.signingInfo ?: return emptyList()
        val signers =
            if (signing.hasMultipleSigners()) signing.apkContentsSigners else signing.signingCertificateHistory
        val digest = MessageDigest.getInstance("SHA-256")
        return signers.orEmpty().map { sig ->
            digest.digest(sig.toByteArray()).joinToString(":") { "%02X".format(it) }
        }
    }

    private fun probeActions(packageName: String?): Map<ComponentKey, List<String>> {
        val found = mutableMapOf<ComponentKey, MutableSet<String>>()
        val flags = PackageManager.MATCH_ALL.toLong() or MATCH_DISABLED
        for (probe in ActionProbe.ALL) {
            val intent = probe.toIntent(packageName)
            val resolved =
                runCatching {
                    when (probe.kind) {
                        ComponentKind.ACTIVITY -> PackageManagerCompat.queryActivities(pm, intent, flags)
                        ComponentKind.SERVICE -> PackageManagerCompat.queryServices(pm, intent, flags)
                        ComponentKind.RECEIVER -> PackageManagerCompat.queryReceivers(pm, intent, flags)
                        ComponentKind.PROVIDER -> emptyList()
                    }
                }.getOrDefault(emptyList())
            for (ri in resolved) {
                val ci: ComponentInfo = ri.activityInfo ?: ri.serviceInfo ?: continue
                found.getOrPut(ComponentKey(probe.kind, ci.packageName, ci.name)) { linkedSetOf() } += probe.action
            }
        }
        return found.mapValues { it.value.toList() }
    }

    private fun launcherEntries(packageName: String?): Set<String> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        packageName?.let(intent::setPackage)
        val flags = PackageManager.MATCH_ALL.toLong() or MATCH_DISABLED
        return PackageManagerCompat.queryActivities(pm, intent, flags).mapNotNull { it.activityInfo?.name }.toSet()
    }

    private data class ComponentKey(
        val kind: ComponentKind,
        val packageName: String,
        val className: String,
    )

    private companion object {
        const val TAG = "PackageScanner"
        const val PER_PACKAGE_PROBE_LIMIT = 8
        val GET_ACTIVITIES = PackageManager.GET_ACTIVITIES.toLong()
        val GET_SERVICES = PackageManager.GET_SERVICES.toLong()
        val GET_RECEIVERS = PackageManager.GET_RECEIVERS.toLong()
        val GET_PROVIDERS = PackageManager.GET_PROVIDERS.toLong()
        val MATCH_DISABLED = PackageManager.MATCH_DISABLED_COMPONENTS.toLong()
        val ALL_COMPONENTS = GET_ACTIVITIES or GET_SERVICES or GET_RECEIVERS or GET_PROVIDERS
    }
}
