package io.github.mikejhill.activityworkbench.data.storage

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.Transaction
import androidx.sqlite.db.SupportSQLiteQuery
import kotlinx.coroutines.flow.Flow

internal data class StampRow(
    val packageName: String,
    val versionCode: Long,
    val lastUpdateTime: Long,
)

@Dao
internal abstract class IndexDao {
    @Query("SELECT packageName, versionCode, lastUpdateTime FROM packages")
    abstract suspend fun stamps(): List<StampRow>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertPackage(entity: PackageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertComponents(entities: List<ComponentEntity>)

    @Query("DELETE FROM components WHERE packageName = :packageName")
    abstract suspend fun deleteComponents(packageName: String)

    @Query("DELETE FROM packages WHERE packageName IN (:packageNames)")
    abstract suspend fun deletePackages(packageNames: List<String>)

    @Transaction
    open suspend fun replace(packages: List<Pair<PackageEntity, List<ComponentEntity>>>) {
        for ((pkg, components) in packages) {
            deleteComponents(pkg.packageName)
            insertPackage(pkg)
            insertComponents(components)
        }
    }

    @RawQuery(observedEntities = [ComponentEntity::class])
    abstract fun search(query: SupportSQLiteQuery): Flow<List<ComponentEntity>>

    @Query("SELECT * FROM packages WHERE packageName = :packageName")
    abstract fun app(packageName: String): Flow<PackageEntity?>

    @Query("SELECT * FROM components WHERE packageName = :packageName ORDER BY kind, className")
    abstract fun components(packageName: String): Flow<List<ComponentEntity>>

    @Query("SELECT COUNT(*) FROM packages")
    abstract fun packageCount(): Flow<Int>
}

@Dao
internal interface SavedLaunchDao {
    @Query("SELECT * FROM saved_launches ORDER BY favourite DESC, name COLLATE NOCASE")
    fun all(): Flow<List<SavedLaunchEntity>>

    @Query("SELECT * FROM saved_launches WHERE id = :id")
    suspend fun get(id: Long): SavedLaunchEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SavedLaunchEntity): Long

    @Query("DELETE FROM saved_launches WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
internal interface LaunchHistoryDao {
    @Query("SELECT * FROM launch_history ORDER BY launchedAt DESC, id DESC LIMIT :limit")
    fun recent(limit: Int): Flow<List<LaunchRecordEntity>>

    @Insert
    suspend fun insert(entity: LaunchRecordEntity)

    @Query(
        "DELETE FROM launch_history WHERE id NOT IN (SELECT id FROM launch_history ORDER BY launchedAt DESC, id DESC LIMIT :keep)",
    )
    suspend fun trim(keep: Int)

    @Query("DELETE FROM launch_history")
    suspend fun clear()
}
