package io.github.mikejhill.activityworkbench.core.domain

/** What identifies one installed version of a package, used to detect changes cheaply. */
public data class PackageStamp(
    val packageName: String,
    val versionCode: Long,
    val lastUpdateTime: Long,
)

/** An installed app's metadata. */
public data class AppPackage(
    val packageName: String,
    val label: String,
    val versionName: String?,
    val versionCode: Long,
    val minSdk: Int,
    val targetSdk: Int,
    val installerPackage: String?,
    val signingSha256: List<String>,
    val requestedPermissions: List<String>,
    val isSystem: Boolean,
    val enabled: Boolean,
    val firstInstallTime: Long,
    val lastUpdateTime: Long,
) {
    /** This version's stamp. */
    val stamp: PackageStamp get() = PackageStamp(packageName, versionCode, lastUpdateTime)
}

/** A package and every component it declares: the unit the scanner produces and the index stores. */
public data class IndexedPackage(
    val app: AppPackage,
    val components: List<AppComponent>,
)

/** Which apps a search covers. */
public enum class AppScope(
    public val label: String,
) {
    ALL("All Apps"),
    USER("User Apps"),
    SYSTEM("System Apps"),
}

/** A component search. Blank [text] matches everything. */
public data class ComponentQuery(
    val text: String = "",
    val kinds: Set<ComponentKind> = setOf(ComponentKind.ACTIVITY),
    val exportedOnly: Boolean = false,
    val launcherOnly: Boolean = false,
    val scope: AppScope = AppScope.ALL,
    val limit: Int = DEFAULT_LIMIT,
) {
    /** Shared constants. */
    public companion object {
        /** Results shown at once; search narrows further. */
        public const val DEFAULT_LIMIT: Int = 300
    }
}
