package io.github.mikejhill.activityworkbench.core.application

import io.github.mikejhill.activityworkbench.core.catalogue.CatalogueEntry
import io.github.mikejhill.activityworkbench.core.domain.AppComponent
import io.github.mikejhill.activityworkbench.core.domain.AppPackage
import io.github.mikejhill.activityworkbench.core.domain.ComponentQuery
import io.github.mikejhill.activityworkbench.core.domain.IndexedPackage
import io.github.mikejhill.activityworkbench.core.domain.LaunchOutcome
import io.github.mikejhill.activityworkbench.core.domain.LaunchRecord
import io.github.mikejhill.activityworkbench.core.domain.PackageStamp
import io.github.mikejhill.activityworkbench.core.domain.SavedLaunch
import io.github.mikejhill.activityworkbench.core.intent.IntentSpec
import io.github.mikejhill.activityworkbench.core.intent.LaunchMode
import kotlinx.coroutines.flow.Flow

/** Reads installed packages from the system. */
public interface PackageScanner {
    /** A cheap listing of every installed package's stamp. */
    public suspend fun stamps(): List<PackageStamp>

    /** Every component and the metadata of each of [packageNames]; packages no longer installed are left out. */
    public suspend fun scan(packageNames: List<String>): List<IndexedPackage>
}

/** The searchable store of indexed packages and components. */
public interface ComponentIndex {
    /** Stamps of the packages currently indexed. */
    public suspend fun stamps(): List<PackageStamp>

    /** Replaces the stored data of each package in [packages]. */
    public suspend fun upsert(packages: List<IndexedPackage>)

    /** Removes [packageNames] and their components. */
    public suspend fun remove(packageNames: Collection<String>)

    /** Components matching [query], app label then component label order. */
    public fun search(query: ComponentQuery): Flow<List<AppComponent>>

    /** One package's metadata, or null when it is not indexed. */
    public fun app(packageName: String): Flow<AppPackage?>

    /** Every indexed component of [packageName]. */
    public fun components(packageName: String): Flow<List<AppComponent>>

    /** The number of indexed packages. */
    public fun packageCount(): Flow<Int>
}

/** Stores saved launches. */
public interface SavedLaunchStore {
    /** Every saved launch, favourites first, then by name. */
    public fun all(): Flow<List<SavedLaunch>>

    /** One saved launch, or null. */
    public suspend fun get(id: Long): SavedLaunch?

    /** Inserts ([SavedLaunch.NEW_ID]) or replaces [launch]; returns its id. */
    public suspend fun save(launch: SavedLaunch): Long

    /** Deletes the launch with [id]. */
    public suspend fun delete(id: Long)
}

/** Stores the launch history. */
public interface LaunchHistory {
    /** The most recent [limit] launches, newest first. */
    public fun recent(limit: Int): Flow<List<LaunchRecord>>

    /** Appends [record]. */
    public suspend fun record(record: LaunchRecord)

    /** Removes every record. */
    public suspend fun clear()
}

/** Sends intents through the platform. */
public interface IntentLauncher {
    /** Sends [spec] as [mode] and reports what happened. Never throws for launch failures. */
    public suspend fun launch(
        spec: IntentSpec,
        mode: LaunchMode,
    ): LaunchOutcome
}

/** Pins launcher shortcuts. */
public interface ShortcutPublisher {
    /** True when the current launcher accepts pinned shortcuts. */
    public fun isSupported(): Boolean

    /** Asks the launcher to pin [launch]; true when the request was shown. */
    public suspend fun requestPin(launch: SavedLaunch): Boolean
}

/** The bundled catalogue of known screens. */
public interface CatalogueSource {
    /** Every catalogue entry, unfiltered. */
    public suspend fun entries(): List<CatalogueEntry>
}

/** Facts about the device that filter the catalogue. */
public data class DeviceProfile(
    val sdk: Int,
    val manufacturer: String,
)
