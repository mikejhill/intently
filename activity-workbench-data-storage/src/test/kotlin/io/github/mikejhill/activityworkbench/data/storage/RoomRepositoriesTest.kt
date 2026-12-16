package io.github.mikejhill.activityworkbench.data.storage

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.mikejhill.activityworkbench.core.domain.AppScope
import io.github.mikejhill.activityworkbench.core.domain.ComponentQuery
import io.github.mikejhill.activityworkbench.core.domain.SavedLaunch
import io.github.mikejhill.activityworkbench.core.intent.Extra
import io.github.mikejhill.activityworkbench.core.intent.ExtraValue
import io.github.mikejhill.activityworkbench.core.intent.IntentSpec
import io.github.mikejhill.activityworkbench.core.intent.LaunchMode
import io.github.mikejhill.activityworkbench.core.testing.TestData.indexedPackage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
class RoomRepositoriesTest {
    private val db = WorkbenchDatabase.inMemory(ApplicationProvider.getApplicationContext())
    private val index = RoomComponentIndex(db)
    private val saved = RoomSavedLaunchStore(db)

    @After
    fun close() = db.close()

    @Test
    fun `search matches every word and honours filters`() =
        runTest {
            index.upsert(
                listOf(
                    indexedPackage("com.example.wifi", activities = listOf("com.example.wifi.ScanActivity", "com.example.wifi.Other")),
                    indexedPackage("android.sys", isSystem = true, activities = listOf("android.sys.WifiPicker")),
                ),
            )

            assertEquals(
                listOf("com.example.wifi.ScanActivity"),
                index.search(ComponentQuery(text = "wifi scan")).first().map { it.className },
            )
            assertEquals(
                listOf("android.sys.WifiPicker"),
                index.search(ComponentQuery(text = "wifi", scope = AppScope.SYSTEM)).first().map { it.className },
            )
            assertEquals(0, index.search(ComponentQuery(text = "100%_")).first().size)
        }

    @Test
    fun `upsert replaces a package's components and remove cascades`() =
        runTest {
            index.upsert(listOf(indexedPackage("com.a", activities = listOf("com.a.One", "com.a.Two"))))
            index.upsert(listOf(indexedPackage("com.a", versionCode = 2, activities = listOf("com.a.Three"))))

            assertEquals(listOf("com.a.Three"), index.components("com.a").first().map { it.className })
            assertEquals(2, index.stamps().single().versionCode)

            index.remove(listOf("com.a"))

            assertEquals(0, index.packageCount().first())
            assertEquals(emptyList(), index.components("com.a").first())
        }

    @Test
    fun `saved launches round trip their intent`() =
        runTest {
            val launch =
                SavedLaunch(
                    id = SavedLaunch.NEW_ID,
                    name = "Camera",
                    intent = IntentSpec(action = "a", extras = listOf(Extra("n", ExtraValue.StringArrayValue(listOf("x", "y"))))),
                    mode = LaunchMode.START_ACTIVITY_FOR_RESULT,
                    iconPackage = "com.cam",
                    tags = listOf("photo", "work"),
                    favourite = true,
                    createdAt = Instant.ofEpochMilli(1000),
                    lastLaunchedAt = null,
                    launchCount = 0,
                )

            val id = saved.save(launch)

            assertEquals(launch.copy(id = id), saved.get(id))
            assertEquals(listOf(launch.copy(id = id)), saved.all().first())
        }
}
