package io.github.mikejhill.intently.data.storage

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
public abstract class IntentlyDatabase : RoomDatabase() {
    internal abstract fun indexDao(): IndexDao

    internal abstract fun savedLaunchDao(): SavedLaunchDao

    internal abstract fun launchHistoryDao(): LaunchHistoryDao

    /** Opening helpers. */
    public companion object {
        /** Opens the on-disk database. */
        public fun open(context: Context): IntentlyDatabase =
            Room.databaseBuilder(context, IntentlyDatabase::class.java, "intently.db").build()

        /** An in-memory database for tests. */
        public fun inMemory(context: Context): IntentlyDatabase =
            Room.inMemoryDatabaseBuilder(context, IntentlyDatabase::class.java).allowMainThreadQueries().build()
    }
}
