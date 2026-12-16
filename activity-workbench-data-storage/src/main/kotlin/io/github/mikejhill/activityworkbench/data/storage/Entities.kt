package io.github.mikejhill.activityworkbench.data.storage

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "packages")
internal data class PackageEntity(
    @PrimaryKey val packageName: String,
    val label: String,
    val versionName: String?,
    val versionCode: Long,
    val minSdk: Int,
    val targetSdk: Int,
    val installerPackage: String?,
    val signingSha256: String,
    val requestedPermissions: String,
    val isSystem: Boolean,
    val enabled: Boolean,
    val firstInstallTime: Long,
    val lastUpdateTime: Long,
)

@Entity(
    tableName = "components",
    primaryKeys = ["packageName", "className", "kind"],
    foreignKeys = [
        ForeignKey(
            entity = PackageEntity::class,
            parentColumns = ["packageName"],
            childColumns = ["packageName"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("packageName"), Index("kind")],
)
internal data class ComponentEntity(
    val packageName: String,
    val className: String,
    val kind: String,
    val label: String?,
    val appLabel: String,
    val exported: Boolean,
    val enabled: Boolean,
    val permission: String?,
    val authority: String?,
    val isLauncherEntry: Boolean,
    val actions: String,
    val isSystemApp: Boolean,
    /** Lowercase concatenation of every searchable field. */
    val searchText: String,
)

@Entity(tableName = "saved_launches")
internal data class SavedLaunchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val name: String,
    val intentJson: String,
    val mode: String,
    val iconPackage: String?,
    val tags: String,
    val favourite: Boolean,
    val createdAt: Long,
    val lastLaunchedAt: Long?,
    val launchCount: Int,
)

@Entity(tableName = "launch_history", indices = [Index("launchedAt")])
internal data class LaunchRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val label: String,
    val intentJson: String,
    val mode: String,
    val launchedAt: Long,
    val succeeded: Boolean,
    val outcome: String,
)
