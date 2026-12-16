package io.github.mikejhill.activityworkbench.app

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import io.github.mikejhill.activityworkbench.core.domain.FailureReason
import io.github.mikejhill.activityworkbench.core.domain.LaunchOutcome
import io.github.mikejhill.activityworkbench.core.intent.IntentUriCodec
import io.github.mikejhill.activityworkbench.core.intent.IntentUriException
import io.github.mikejhill.activityworkbench.core.intent.LaunchMode
import io.github.mikejhill.activityworkbench.platform.shortcuts.TrampolineContract
import kotlinx.coroutines.launch

/**
 * Invisible, exported entry point for pinned shortcuts and automation apps. It runs one launch
 * (see [TrampolineContract]) and finishes. Intents from other apps cannot target this app's own
 * components or grant URI permissions, so the trampoline cannot be used to reach anything the
 * caller could not reach itself, beyond replaying saved launches.
 */
class LaunchTrampolineActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        container.activityHost.attach(this)
        lifecycleScope.launch {
            val outcome = run(intent)
            if (outcome is LaunchOutcome.Failed) {
                Toast
                    .makeText(
                        this@LaunchTrampolineActivity,
                        "${outcome.summary}: ${outcome.detail}",
                        Toast.LENGTH_LONG,
                    ).show()
            }
            finish()
        }
    }

    override fun onDestroy() {
        container.activityHost.detach(this)
        super.onDestroy()
    }

    private suspend fun run(intent: Intent): LaunchOutcome {
        val launch = container.launchIntent
        val savedId =
            intent.getLongExtra(TrampolineContract.EXTRA_SAVED_LAUNCH_ID, -1).takeIf { it > 0 }
                ?: intent.data
                    ?.takeIf { it.scheme == TrampolineContract.SCHEME && it.host == TrampolineContract.HOST_LAUNCH }
                    ?.lastPathSegment
                    ?.toLongOrNull()
        if (savedId != null) {
            val saved =
                container.saved.get(savedId)
                    ?: return LaunchOutcome.Failed(FailureReason.INVALID, "Saved launch $savedId no longer exists.")
            return launch(saved.intent, shortcutMode(saved.mode), saved.name, saved.id)
        }

        val uri =
            intent.getStringExtra(TrampolineContract.EXTRA_INTENT_URI)
                ?: return LaunchOutcome.Failed(FailureReason.INVALID, "Pass a saved launch id or an intent URI.")
        val spec =
            try {
                IntentUriCodec.decode(uri)
            } catch (e: IntentUriException) {
                return LaunchOutcome.Failed(FailureReason.INVALID, e.message.orEmpty())
            }
        if (spec.component?.packageName == packageName || spec.packageName == packageName) {
            return LaunchOutcome.Failed(
                FailureReason.SECURITY,
                "The trampoline does not open Activity Workbench's own components.",
            )
        }
        val mode =
            intent.getStringExtra(TrampolineContract.EXTRA_MODE)?.let { name ->
                LaunchMode.entries.firstOrNull { it.name.equals(name, ignoreCase = true) }
            } ?: LaunchMode.START_ACTIVITY
        // Grant flags would lend this app's URI access to the target.
        return launch(spec.copy(flags = spec.flags and GRANT_FLAGS.inv()), shortcutMode(mode))
    }

    /** Results cannot be returned through a trampoline, so start-for-result becomes a plain start. */
    private fun shortcutMode(mode: LaunchMode): LaunchMode =
        if (mode == LaunchMode.START_ACTIVITY_FOR_RESULT) LaunchMode.START_ACTIVITY else mode

    private companion object {
        const val GRANT_FLAGS =
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or Intent.FLAG_GRANT_PREFIX_URI_PERMISSION
    }
}
