package io.github.mikejhill.activityworkbench.core.application

import io.github.mikejhill.activityworkbench.core.domain.FailureReason
import io.github.mikejhill.activityworkbench.core.domain.LaunchOutcome
import io.github.mikejhill.activityworkbench.core.domain.LaunchRecord
import io.github.mikejhill.activityworkbench.core.intent.IntentSpec
import io.github.mikejhill.activityworkbench.core.intent.LaunchMode
import java.time.Clock

/** Sends an intent, records it in the history and, for saved launches, updates their usage. */
public class LaunchIntent(
    private val launcher: IntentLauncher,
    private val history: LaunchHistory,
    private val saved: SavedLaunchStore,
    private val clock: Clock,
) {
    /** Checks [spec], sends it as [mode] and records the outcome under [label]. */
    public suspend operator fun invoke(
        spec: IntentSpec,
        mode: LaunchMode,
        label: String = spec.summary(),
        savedLaunchId: Long? = null,
    ): LaunchOutcome {
        val problems = spec.problems(mode)
        val outcome =
            if (problems.isNotEmpty()) {
                LaunchOutcome.Failed(FailureReason.INVALID, problems.joinToString(" "))
            } else {
                launcher.launch(spec, mode)
            }
        val now = clock.instant()
        history.record(
            LaunchRecord(
                id = 0,
                label = label,
                intent = spec,
                mode = mode,
                launchedAt = now,
                succeeded = outcome !is LaunchOutcome.Failed,
                outcome = outcome.summary,
            ),
        )
        if (savedLaunchId != null && outcome !is LaunchOutcome.Failed) {
            saved.get(savedLaunchId)?.let { launch ->
                saved.save(launch.copy(lastLaunchedAt = now, launchCount = launch.launchCount + 1))
            }
        }
        return outcome
    }

    /** Launches the saved launch with [id]; fails with [FailureReason.INVALID] when it no longer exists. */
    public suspend fun saved(id: Long): LaunchOutcome {
        val launch =
            saved.get(id) ?: return LaunchOutcome.Failed(FailureReason.INVALID, "Saved launch $id no longer exists.")
        return invoke(launch.intent, launch.mode, launch.name, launch.id)
    }
}
