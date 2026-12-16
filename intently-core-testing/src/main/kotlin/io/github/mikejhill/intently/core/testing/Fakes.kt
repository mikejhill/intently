package io.github.mikejhill.activityworkbench.core.testing

import io.github.mikejhill.activityworkbench.core.application.CatalogueSource
import io.github.mikejhill.activityworkbench.core.application.ComponentIndex
import io.github.mikejhill.activityworkbench.core.application.IntentLauncher
import io.github.mikejhill.activityworkbench.core.application.LaunchHistory
import io.github.mikejhill.activityworkbench.core.application.PackageScanner
import io.github.mikejhill.activityworkbench.core.application.SavedLaunchStore
import io.github.mikejhill.activityworkbench.core.catalogue.CatalogueEntry
import io.github.mikejhill.activityworkbench.core.domain.AppComponent
import io.github.mikejhill.activityworkbench.core.domain.AppPackage
import io.github.mikejhill.activityworkbench.core.domain.AppScope
import io.github.mikejhill.activityworkbench.core.domain.ComponentQuery
import io.github.mikejhill.activityworkbench.core.domain.IndexedPackage
import io.github.mikejhill.activityworkbench.core.domain.LaunchOutcome
import io.github.mikejhill.activityworkbench.core.domain.LaunchRecord
import io.github.mikejhill.activityworkbench.core.domain.PackageStamp
import io.github.mikejhill.activityworkbench.core.domain.SavedLaunch
import io.github.mikejhill.activityworkbench.core.intent.IntentSpec
import io.github.mikejhill.activityworkbench.core.intent.LaunchMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** A [PackageScanner] over an editable map of installed packages. */
public class FakePackageScanner(
    installed: List<IndexedPackage> = emptyList(),
) : PackageScanner {
    /** Installed packages by name. */
    public val installed: MutableMap<String, IndexedPackage> =
        installed
            .associateBy { it.app.packageName }
            .toMutableMap()

    /** Package names passed to [scan], in order. */
    public val scanned: MutableList<String> = mutableListOf()

    override suspend fun stamps(): List<PackageStamp> = installed.values.map { it.app.stamp }

    override suspend fun scan(packageNames: List<String>): List<IndexedPackage> {
        scanned += packageNames
        return packageNames.mapNotNull { installed[it] }
    }
}

/** An in-memory [ComponentIndex] with simple substring search. */
public class FakeComponentIndex : ComponentIndex {
    private val packages = MutableStateFlow<Map<String, IndexedPackage>>(emptyMap())

    /** The stored packages. */
    public val stored: Map<String, IndexedPackage> get() = packages.value

    override suspend fun stamps(): List<PackageStamp> = packages.value.values.map { it.app.stamp }

    override suspend fun upsert(packages: List<IndexedPackage>) {
        this.packages.update { current -> current + packages.associateBy { it.app.packageName } }
    }

    override suspend fun remove(packageNames: Collection<String>) {
        packages.update { it - packageNames.toSet() }
    }

    override fun search(query: ComponentQuery): Flow<List<AppComponent>> =
        packages.map { all ->
            all.values
                .flatMap { it.components }
                .filter { c ->
                    c.kind in query.kinds &&
                        (!query.exportedOnly || c.exported) &&
                        (!query.launcherOnly || c.isLauncherEntry) &&
                        when (query.scope) {
                            AppScope.ALL -> true
                            AppScope.USER -> !c.isSystemApp
                            AppScope.SYSTEM -> c.isSystemApp
                        } &&
                        listOfNotNull(c.label, c.appLabel, c.className, c.packageName, *c.actions.toTypedArray())
                            .any { it.contains(query.text.trim(), ignoreCase = true) }
                }.take(query.limit)
        }

    override fun app(packageName: String): Flow<AppPackage?> = packages.map { it[packageName]?.app }

    override fun components(packageName: String): Flow<List<AppComponent>> =
        packages.map { it[packageName]?.components.orEmpty() }

    override fun packageCount(): Flow<Int> = packages.map { it.size }
}

/** An in-memory [SavedLaunchStore]. */
public class FakeSavedLaunchStore : SavedLaunchStore {
    private val launches = MutableStateFlow<Map<Long, SavedLaunch>>(emptyMap())
    private var nextId = 1L

    override fun all(): Flow<List<SavedLaunch>> =
        launches.map { all ->
            all.values.sortedWith(compareByDescending<SavedLaunch> { it.favourite }.thenBy { it.name })
        }

    override suspend fun get(id: Long): SavedLaunch? = launches.value[id]

    override suspend fun save(launch: SavedLaunch): Long {
        val id = if (launch.id == SavedLaunch.NEW_ID) nextId++ else launch.id
        launches.update { it + (id to launch.copy(id = id)) }
        return id
    }

    override suspend fun delete(id: Long) {
        launches.update { it - id }
    }
}

/** An in-memory [LaunchHistory]. */
public class FakeLaunchHistory : LaunchHistory {
    private val records = MutableStateFlow<List<LaunchRecord>>(emptyList())

    /** Every record, oldest first. */
    public val all: List<LaunchRecord> get() = records.value

    override fun recent(limit: Int): Flow<List<LaunchRecord>> = records.map { it.reversed().take(limit) }

    override suspend fun record(record: LaunchRecord) {
        records.update { it + record.copy(id = it.size + 1L) }
    }

    override suspend fun clear() {
        records.value = emptyList()
    }
}

/** An [IntentLauncher] that returns [outcome] and remembers what it was asked to send. */
public class FakeIntentLauncher(
    public var outcome: LaunchOutcome = LaunchOutcome.Delivered,
) : IntentLauncher {
    /** Every launch request, in order. */
    public val sent: MutableList<Pair<IntentSpec, LaunchMode>> = mutableListOf()

    override suspend fun launch(
        spec: IntentSpec,
        mode: LaunchMode,
    ): LaunchOutcome {
        sent += spec to mode
        return outcome
    }
}

/** A [CatalogueSource] over a fixed list. */
public class FakeCatalogueSource(
    private val entries: List<CatalogueEntry>,
) : CatalogueSource {
    override suspend fun entries(): List<CatalogueEntry> = entries
}
