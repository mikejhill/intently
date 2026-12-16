package io.github.mikejhill.activityworkbench.core.application

import io.github.mikejhill.activityworkbench.core.domain.FailureReason
import io.github.mikejhill.activityworkbench.core.domain.LaunchOutcome
import io.github.mikejhill.activityworkbench.core.domain.SavedLaunch
import io.github.mikejhill.activityworkbench.core.intent.IntentSpec
import io.github.mikejhill.activityworkbench.core.intent.LaunchMode
import io.github.mikejhill.activityworkbench.core.testing.FakeIntentLauncher
import io.github.mikejhill.activityworkbench.core.testing.FakeLaunchHistory
import io.github.mikejhill.activityworkbench.core.testing.FakeSavedLaunchStore
import kotlinx.coroutines.test.runTest
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class LaunchIntentTest {
    private val now = Instant.parse("2026-12-16T12:00:00Z")
    private val launcher = FakeIntentLauncher()
    private val history = FakeLaunchHistory()
    private val saved = FakeSavedLaunchStore()
    private val launch = LaunchIntent(launcher, history, saved, Clock.fixed(now, ZoneOffset.UTC))
    private val wifi = IntentSpec(action = "android.settings.WIFI_SETTINGS")

    @Test
    fun `sends the intent and records a successful launch`() =
        runTest {
            val outcome = launch(wifi, LaunchMode.START_ACTIVITY, "Wi-Fi")

            assertEquals(LaunchOutcome.Delivered, outcome)
            assertEquals(listOf(wifi to LaunchMode.START_ACTIVITY), launcher.sent)
            val record = history.all.single()
            assertEquals("Wi-Fi", record.label)
            assertEquals(now, record.launchedAt)
            assertTrue(record.succeeded)
        }

    @Test
    fun `refuses an invalid intent without calling the launcher`() =
        runTest {
            val outcome = assertIs<LaunchOutcome.Failed>(launch(IntentSpec(), LaunchMode.START_ACTIVITY))

            assertEquals(FailureReason.INVALID, outcome.reason)
            assertTrue(launcher.sent.isEmpty())
            assertEquals(false, history.all.single().succeeded)
        }

    @Test
    fun `records failures from the launcher`() =
        runTest {
            launcher.outcome = LaunchOutcome.Failed(FailureReason.NOT_EXPORTED, "x")

            launch(wifi, LaunchMode.START_ACTIVITY)

            assertEquals("Not Exported", history.all.single().outcome)
        }

    @Test
    fun `launching a saved launch counts the use`() =
        runTest {
            val id = saved.save(savedLaunch())

            launch.saved(id)

            val updated = saved.get(id)!!
            assertEquals(1, updated.launchCount)
            assertEquals(now, updated.lastLaunchedAt)
        }

    @Test
    fun `a missing saved launch fails cleanly`() =
        runTest {
            assertEquals(FailureReason.INVALID, assertIs<LaunchOutcome.Failed>(launch.saved(99)).reason)
        }

    private fun savedLaunch() =
        SavedLaunch(
            id = SavedLaunch.NEW_ID,
            name = "Wi-Fi",
            intent = wifi,
            mode = LaunchMode.START_ACTIVITY,
            iconPackage = null,
            tags = emptyList(),
            favourite = false,
            createdAt = now,
            lastLaunchedAt = null,
            launchCount = 0,
        )
}
