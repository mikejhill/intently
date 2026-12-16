package io.github.mikejhill.activityworkbench.core.application

/**
 * Brings the index up to date with installed packages: rescans packages that are new or whose
 * version or update time changed, and drops packages that are gone.
 */
public class RefreshIndex(
    private val scanner: PackageScanner,
    private val index: ComponentIndex,
) {
    /** Refreshes every changed package. */
    public suspend operator fun invoke(): RefreshSummary {
        val installed = scanner.stamps().associateBy { it.packageName }
        val indexed = index.stamps().associateBy { it.packageName }
        val removed = indexed.keys - installed.keys
        val changed = installed.values.filter { indexed[it.packageName] != it }.map { it.packageName }
        val added = changed.count { it !in indexed }
        val scanned = if (changed.isEmpty()) emptyList() else scanner.scan(changed)
        scanned.chunked(BATCH_SIZE).forEach { index.upsert(it) }
        if (removed.isNotEmpty()) index.remove(removed)
        return RefreshSummary(added = added, updated = changed.size - added, removed = removed.size)
    }

    /** Rescans one package after a change broadcast, or removes it if it is gone. */
    public suspend fun refreshPackage(packageName: String) {
        val scanned = scanner.scan(listOf(packageName)).singleOrNull()
        if (scanned == null) index.remove(listOf(packageName)) else index.upsert(listOf(scanned))
    }

    private companion object {
        const val BATCH_SIZE = 25
    }
}

/** What a refresh changed. */
public data class RefreshSummary(
    val added: Int,
    val updated: Int,
    val removed: Int,
)
