package io.github.mikejhill.activityworkbench.core.domain

import io.github.mikejhill.activityworkbench.core.intent.IntentSpec
import io.github.mikejhill.activityworkbench.core.intent.LaunchMode
import java.time.Instant

/** A named intent the user kept, to launch again, pin or call from automation apps. */
public data class SavedLaunch(
    val id: Long,
    val name: String,
    val intent: IntentSpec,
    val mode: LaunchMode,
    val iconPackage: String?,
    val tags: List<String>,
    val favourite: Boolean,
    val createdAt: Instant,
    val lastLaunchedAt: Instant?,
    val launchCount: Int,
) {
    init {
        require(name.isNotBlank()) { "A saved launch needs a name." }
    }

    /** Shared constants. */
    public companion object {
        /** The id of a launch not yet stored. */
        public const val NEW_ID: Long = 0
    }
}

/** One entry in the launch history. */
public data class LaunchRecord(
    val id: Long,
    val label: String,
    val intent: IntentSpec,
    val mode: LaunchMode,
    val launchedAt: Instant,
    val succeeded: Boolean,
    val outcome: String,
)
