package io.github.mikejhill.activityworkbench.platform.shortcuts

/**
 * The public interface of the launch trampoline: an exported, invisible activity that pinned
 * shortcuts and automation apps (Tasker, MacroDroid, `adb`) call to run a launch.
 *
 * Send [ACTION_LAUNCH] to the trampoline component with exactly one of:
 * - [EXTRA_SAVED_LAUNCH_ID] (long): runs a saved launch, counted in its history.
 * - [EXTRA_INTENT_URI] (string): an `intent:` URI as `Intent.toUri(URI_INTENT_SCHEME)` writes it,
 *   with [EXTRA_MODE] naming how to send it (default `START_ACTIVITY`).
 * A data URI of the form `activityworkbench://launch/<id>` also runs a saved launch.
 */
public object TrampolineContract {
    /** The action every trampoline call uses. */
    public const val ACTION_LAUNCH: String = "io.github.mikejhill.activityworkbench.action.LAUNCH"

    /** Long extra: the saved launch to run. */
    public const val EXTRA_SAVED_LAUNCH_ID: String = "saved_launch_id"

    /** String extra: an intent URI to send. */
    public const val EXTRA_INTENT_URI: String = "intent_uri"

    /** String extra: a `LaunchMode` name for [EXTRA_INTENT_URI]. */
    public const val EXTRA_MODE: String = "mode"

    /** URI scheme for saved-launch deep links. */
    public const val SCHEME: String = "activityworkbench"

    /** URI host for saved-launch deep links. */
    public const val HOST_LAUNCH: String = "launch"

    /** The trampoline activity's class name, in the app package. */
    public const val TRAMPOLINE_CLASS: String = "io.github.mikejhill.activityworkbench.app.LaunchTrampolineActivity"
}
