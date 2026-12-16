package io.github.mikejhill.activityworkbench.core.intent

/** How an intent is delivered. */
public enum class LaunchMode(
    public val label: String,
) {
    START_ACTIVITY("Start Activity"),
    START_ACTIVITY_FOR_RESULT("Start for Result"),
    SEND_BROADCAST("Send Broadcast"),
    START_SERVICE("Start Service"),
}
