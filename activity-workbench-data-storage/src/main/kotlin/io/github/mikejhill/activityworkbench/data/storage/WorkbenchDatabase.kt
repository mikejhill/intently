package io.github.mikejhill.activityworkbench.data.storage

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/** The app's one database: the component index, saved launches and launch history. */
@Database(
    entities = [PackageEntity::class, ComponentEntity::class, SavedLaunchEntity::class, LaunchRecordEntity::class],
    version = 1,
    exportSchema = true,
)
public abstract class WorkbenchDatabase : RoomDatabase() {
    internal abstract fun indexDao(): IndexDao

    internal abstract fun savedLaunchDao(): SavedLaunchDao

    internal abstract fun launchHistoryDao(): LaunchHistoryDao

    /** Opening helpers. */
    public companion object {
        /** Opens the on-disk database. */
        public fun open(context: Context): WorkbenchDatabase =
            Room.databaseBuilder(context, WorkbenchDatabase::class.java, "workbench.db").build()

        /** An in-memory database for tests. */
        public fun inMemory(context: Context): WorkbenchDatabase =
            Room.inMemoryDatabaseBuilder(context, WorkbenchDatabase::class.java).allowMainThreadQueries().build()
    }
}
