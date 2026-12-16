package io.github.mikejhill.activityworkbench.core.domain

/** What happened when an intent was sent. */
public sealed interface LaunchOutcome {
    /** A one-line description for history and messages. */
    public val summary: String

    /** The intent was delivered (activity started, broadcast sent or service started). */
    public data object Delivered : LaunchOutcome {
        override val summary: String get() = "Delivered"
    }

    /** A start-for-result activity finished and returned a result. */
    public data class ResultReturned(
        val resultCode: Int,
        val data: String?,
        val extras: List<Pair<String, String>>,
    ) : LaunchOutcome {
        override val summary: String get() = "Result ${resultCodeName(resultCode)}"
    }

    /** The intent could not be delivered. */
    public data class Failed(
        val reason: FailureReason,
        val detail: String,
    ) : LaunchOutcome {
        override val summary: String get() = reason.title
    }

    /** Shared helpers. */
    public companion object {
        /** `RESULT_OK`, `RESULT_CANCELED` or `RESULT_FIRST_USER + n` for [code]. */
        public fun resultCodeName(code: Int): String =
            when (code) {
                -1 -> "OK (-1)"
                0 -> "Canceled (0)"
                else -> "User Code ($code)"
            }
    }
}

/** Why a launch failed, phrased for the person who tried it. */
public enum class FailureReason(
    public val title: String,
    public val explanation: String,
) {
    NOT_EXPORTED(
        "Not Exported",
        "The app keeps this component private (exported=false). Only the app itself, or root, can start it.",
    ),
    PERMISSION_DENIED(
        "Permission Denied",
        "The component requires a permission Activity Workbench does not hold.",
    ),
    NOT_FOUND(
        "Nothing Handles This Intent",
        "No installed component matches. Check the action, data and component, or the app may be disabled.",
    ),
    SECURITY(
        "Blocked by Android",
        "Android refused the request for security reasons.",
    ),
    BACKGROUND_RESTRICTED(
        "Background Start Blocked",
        "Android does not allow this service to start right now.",
    ),
    INVALID(
        "Invalid Intent",
        "The intent is incomplete or malformed.",
    ),
    OTHER(
        "Launch Failed",
        "The launch failed unexpectedly.",
    ),
}
