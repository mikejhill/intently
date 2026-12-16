package io.github.mikejhill.intently.data.storage

import androidx.sqlite.db.SimpleSQLiteQuery
import io.github.mikejhill.intently.core.application.ComponentIndex
import io.github.mikejhill.intently.core.application.LaunchHistory
import io.github.mikejhill.intently.core.application.SavedLaunchStore
import io.github.mikejhill.intently.core.domain.AppComponent
import io.github.mikejhill.intently.core.domain.AppPackage
import io.github.mikejhill.intently.core.domain.AppScope
import io.github.mikejhill.intently.core.domain.ComponentQuery
import io.github.mikejhill.intently.core.domain.IndexedPackage
import io.github.mikejhill.intently.core.domain.LaunchRecord
import io.github.mikejhill.intently.core.domain.PackageStamp
import io.github.mikejhill.intently.core.domain.SavedLaunch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** [ComponentIndex] backed by Room. */
public class RoomComponentIndex(
    database: IntentlyDatabase,
) : ComponentIndex {
    private val dao = database.indexDao()

    override suspend fun stamps(): List<PackageStamp> =
        dao.stamps().map { PackageStamp(it.packageName, it.versionCode, it.lastUpdateTime) }

    override suspend fun upsert(packages: List<IndexedPackage>) {
        dao.replace(packages.map { it.app.toEntity() to it.components.map { c -> c.toEntity() } })
    }

    override suspend fun remove(packageNames: Collection<String>) {
        packageNames.chunked(SQL_VARIABLE_BATCH).forEach { dao.deletePackages(it) }
    }

    override fun search(query: ComponentQuery): Flow<List<AppComponent>> =
        dao.search(buildSearch(query)).map { rows -> rows.map { it.toDomain() } }

    override fun app(packageName: String): Flow<AppPackage?> = dao.app(packageName).map { it?.toDomain() }

    override fun components(packageName: String): Flow<List<AppComponent>> =
        dao.components(packageName).map { rows -> rows.map { it.toDomain() } }

    override fun packageCount(): Flow<Int> = dao.packageCount()

    internal companion object {
        private const val SQL_VARIABLE_BATCH = 500

        /** Every word of the text must appear in the component's search text. */
        fun buildSearch(query: ComponentQuery): SimpleSQLiteQuery {
            val where = mutableListOf<String>()
            val args = mutableListOf<Any>()
            where += "kind IN (${query.kinds.joinToString(",") { "?" }})"
            args.addAll(query.kinds.map { it.name })
            if (query.exportedOnly) where += "exported = 1"
            if (query.launcherOnly) where += "isLauncherEntry = 1"
            when (query.scope) {
                AppScope.ALL -> Unit
                AppScope.USER -> where += "isSystemApp = 0"
                AppScope.SYSTEM -> where += "isSystemApp = 1"
            }
            query.text
                .lowercase()
                .split(Regex("\\s+"))
                .filter { it.isNotEmpty() }
                .forEach { word ->
                    where += "searchText LIKE ? ESCAPE '\\'"
                    args += "%" + word.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%"
                }
            val sql =
                "SELECT * FROM components WHERE ${where.joinToString(" AND ")} " +
                    "ORDER BY isLauncherEntry DESC, appLabel COLLATE NOCASE, label COLLATE NOCASE, className LIMIT ?"
            args += query.limit
            return SimpleSQLiteQuery(sql, args.toTypedArray())
        }
    }
}

/** [SavedLaunchStore] backed by Room. */
public class RoomSavedLaunchStore(
    database: IntentlyDatabase,
) : SavedLaunchStore {
    private val dao = database.savedLaunchDao()

    override fun all(): Flow<List<SavedLaunch>> = dao.all().map { rows -> rows.mapNotNull { it.toDomainOrNull() } }

    override suspend fun get(id: Long): SavedLaunch? = dao.get(id)?.toDomainOrNull()

    override suspend fun save(launch: SavedLaunch): Long = dao.upsert(launch.toEntity())

    override suspend fun delete(id: Long) {
        dao.delete(id)
    }
}

/** [LaunchHistory] backed by Room. Keeps the newest [keep] records. */
public class RoomLaunchHistory(
    database: IntentlyDatabase,
    private val keep: Int = DEFAULT_KEEP,
) : LaunchHistory {
    private val dao = database.launchHistoryDao()

    override fun recent(limit: Int): Flow<List<LaunchRecord>> =
        dao.recent(limit).map { rows -> rows.mapNotNull { it.toDomainOrNull() } }

    override suspend fun record(record: LaunchRecord) {
        dao.insert(record.toEntity())
        dao.trim(keep)
    }

    override suspend fun clear() {
        dao.clear()
    }

    private companion object {
        const val DEFAULT_KEEP = 500
    }
}
