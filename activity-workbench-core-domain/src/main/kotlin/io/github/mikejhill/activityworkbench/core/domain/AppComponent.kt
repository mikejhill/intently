package io.github.mikejhill.activityworkbench.core.domain

import io.github.mikejhill.activityworkbench.core.intent.ComponentName

/** The four kinds of component an app can declare in its manifest. */
public enum class ComponentKind(
    public val label: String,
) {
    ACTIVITY("Activity"),
    SERVICE("Service"),
    RECEIVER("Receiver"),
    PROVIDER("Provider"),
}

/** One manifest component, as indexed. */
public data class AppComponent(
    val packageName: String,
    val className: String,
    val kind: ComponentKind,
    val label: String?,
    val appLabel: String,
    val exported: Boolean,
    val enabled: Boolean,
    val permission: String?,
    val authority: String?,
    val isLauncherEntry: Boolean,
    val actions: List<String>,
    val isSystemApp: Boolean,
) {
    /** The component's name. */
    val component: ComponentName get() = ComponentName(packageName, className)

    /** The component's own label, else the last segment of its class name. */
    val displayLabel: String get() = label?.takeIf { it.isNotBlank() } ?: className.substringAfterLast('.')

    /** True when another app may start it: exported, enabled and not guarded by a permission. */
    val isOpenToOthers: Boolean get() = exported && enabled && permission == null
}
