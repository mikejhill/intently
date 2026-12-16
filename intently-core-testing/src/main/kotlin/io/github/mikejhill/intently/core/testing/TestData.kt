package io.github.mikejhill.activityworkbench.core.testing

import io.github.mikejhill.activityworkbench.core.domain.AppComponent
import io.github.mikejhill.activityworkbench.core.domain.AppPackage
import io.github.mikejhill.activityworkbench.core.domain.ComponentKind
import io.github.mikejhill.activityworkbench.core.domain.IndexedPackage

/** Builders for test data with sensible defaults. */
public object TestData {
    /** A package with [activities] activity class names, all exported. */
    public fun indexedPackage(
        packageName: String,
        versionCode: Long = 1,
        lastUpdateTime: Long = 1,
        isSystem: Boolean = false,
        activities: List<String> = listOf("$packageName.MainActivity"),
    ): IndexedPackage {
        val label = packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
        return IndexedPackage(
            app =
                AppPackage(
                    packageName = packageName,
                    label = label,
                    versionName = "1.0",
                    versionCode = versionCode,
                    minSdk = 31,
                    targetSdk = 36,
                    installerPackage = null,
                    signingSha256 = emptyList(),
                    requestedPermissions = emptyList(),
                    isSystem = isSystem,
                    enabled = true,
                    firstInstallTime = 0,
                    lastUpdateTime = lastUpdateTime,
                ),
            components =
                activities.map {
                    AppComponent(
                        packageName = packageName,
                        className = it,
                        kind = ComponentKind.ACTIVITY,
                        label = null,
                        appLabel = label,
                        exported = true,
                        enabled = true,
                        permission = null,
                        authority = null,
                        isLauncherEntry = false,
                        actions = emptyList(),
                        isSystemApp = isSystem,
                    )
                },
        )
    }
}
