package io.github.mikejhill.activityworkbench.data.storage

import io.github.mikejhill.activityworkbench.core.domain.AppComponent
import io.github.mikejhill.activityworkbench.core.domain.AppPackage
import io.github.mikejhill.activityworkbench.core.domain.ComponentKind
import io.github.mikejhill.activityworkbench.core.domain.LaunchRecord
import io.github.mikejhill.activityworkbench.core.domain.SavedLaunch
import io.github.mikejhill.activityworkbench.core.intent.IntentSpecJson
import io.github.mikejhill.activityworkbench.core.intent.LaunchMode
import java.time.Instant

private const val SEPARATOR = "\n"

private fun List<String>.joined(): String = joinToString(SEPARATOR)

private fun String.split(): List<String> = if (isEmpty()) emptyList() else split(SEPARATOR)

internal fun AppPackage.toEntity() =
    PackageEntity(
        packageName = packageName,
        label = label,
        versionName = versionName,
        versionCode = versionCode,
        minSdk = minSdk,
        targetSdk = targetSdk,
        installerPackage = installerPackage,
        signingSha256 = signingSha256.joined(),
        requestedPermissions = requestedPermissions.joined(),
        isSystem = isSystem,
        enabled = enabled,
        firstInstallTime = firstInstallTime,
        lastUpdateTime = lastUpdateTime,
    )

internal fun PackageEntity.toDomain() =
    AppPackage(
        packageName = packageName,
        label = label,
        versionName = versionName,
        versionCode = versionCode,
        minSdk = minSdk,
        targetSdk = targetSdk,
        installerPackage = installerPackage,
        signingSha256 = signingSha256.split(),
        requestedPermissions = requestedPermissions.split(),
        isSystem = isSystem,
        enabled = enabled,
        firstInstallTime = firstInstallTime,
        lastUpdateTime = lastUpdateTime,
    )

internal fun AppComponent.toEntity() =
    ComponentEntity(
        packageName = packageName,
        className = className,
        kind = kind.name,
        label = label,
        appLabel = appLabel,
        exported = exported,
        enabled = enabled,
        permission = permission,
        authority = authority,
        isLauncherEntry = isLauncherEntry,
        actions = actions.joined(),
        isSystemApp = isSystemApp,
        searchText =
            listOfNotNull(label, appLabel, className, packageName, authority, *actions.toTypedArray())
                .joinToString(" ")
                .lowercase(),
    )

internal fun ComponentEntity.toDomain() =
    AppComponent(
        packageName = packageName,
        className = className,
        kind = ComponentKind.valueOf(kind),
        label = label,
        appLabel = appLabel,
        exported = exported,
        enabled = enabled,
        permission = permission,
        authority = authority,
        isLauncherEntry = isLauncherEntry,
        actions = actions.split(),
        isSystemApp = isSystemApp,
    )

internal fun SavedLaunch.toEntity() =
    SavedLaunchEntity(
        id = id,
        name = name,
        intentJson = IntentSpecJson.encode(intent),
        mode = mode.name,
        iconPackage = iconPackage,
        tags = tags.joined(),
        favourite = favourite,
        createdAt = createdAt.toEpochMilli(),
        lastLaunchedAt = lastLaunchedAt?.toEpochMilli(),
        launchCount = launchCount,
    )

/** Null when the row was written by a newer version this one cannot read. */
internal fun SavedLaunchEntity.toDomainOrNull(): SavedLaunch? =
    runCatching {
        SavedLaunch(
            id = id,
            name = name,
            intent = IntentSpecJson.decode(intentJson),
            mode = LaunchMode.valueOf(mode),
            iconPackage = iconPackage,
            tags = tags.split(),
            favourite = favourite,
            createdAt = Instant.ofEpochMilli(createdAt),
            lastLaunchedAt = lastLaunchedAt?.let(Instant::ofEpochMilli),
            launchCount = launchCount,
        )
    }.getOrNull()

internal fun LaunchRecord.toEntity() =
    LaunchRecordEntity(
        id = id,
        label = label,
        intentJson = IntentSpecJson.encode(intent),
        mode = mode.name,
        launchedAt = launchedAt.toEpochMilli(),
        succeeded = succeeded,
        outcome = outcome,
    )

internal fun LaunchRecordEntity.toDomainOrNull(): LaunchRecord? =
    runCatching {
        LaunchRecord(
            id = id,
            label = label,
            intent = IntentSpecJson.decode(intentJson),
            mode = LaunchMode.valueOf(mode),
            launchedAt = Instant.ofEpochMilli(launchedAt),
            succeeded = succeeded,
            outcome = outcome,
        )
    }.getOrNull()
