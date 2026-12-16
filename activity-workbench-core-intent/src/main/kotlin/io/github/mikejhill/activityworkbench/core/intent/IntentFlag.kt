package io.github.mikejhill.activityworkbench.core.intent

/**
 * Named `Intent.FLAG_*` values the editor offers. Receiver flags reuse bits of activity flags,
 * so each flag says which launch modes it applies to.
 */
@Suppress("MagicNumber") // The values are Android's published constants.
public enum class IntentFlag(
    public val constantName: String,
    public val value: Int,
    public val scope: Scope,
) {
    GRANT_READ_URI_PERMISSION("FLAG_GRANT_READ_URI_PERMISSION", 0x00000001, Scope.ANY),
    GRANT_WRITE_URI_PERMISSION("FLAG_GRANT_WRITE_URI_PERMISSION", 0x00000002, Scope.ANY),
    FROM_BACKGROUND("FLAG_FROM_BACKGROUND", 0x00000004, Scope.ANY),
    DEBUG_LOG_RESOLUTION("FLAG_DEBUG_LOG_RESOLUTION", 0x00000008, Scope.ANY),
    EXCLUDE_STOPPED_PACKAGES("FLAG_EXCLUDE_STOPPED_PACKAGES", 0x00000010, Scope.ANY),
    INCLUDE_STOPPED_PACKAGES("FLAG_INCLUDE_STOPPED_PACKAGES", 0x00000020, Scope.ANY),
    ACTIVITY_REQUIRE_DEFAULT("FLAG_ACTIVITY_REQUIRE_DEFAULT", 0x00000200, Scope.ACTIVITY),
    ACTIVITY_REQUIRE_NON_BROWSER("FLAG_ACTIVITY_REQUIRE_NON_BROWSER", 0x00000400, Scope.ACTIVITY),
    ACTIVITY_MATCH_EXTERNAL("FLAG_ACTIVITY_MATCH_EXTERNAL", 0x00000800, Scope.ACTIVITY),
    ACTIVITY_LAUNCH_ADJACENT("FLAG_ACTIVITY_LAUNCH_ADJACENT", 0x00001000, Scope.ACTIVITY),
    ACTIVITY_RETAIN_IN_RECENTS("FLAG_ACTIVITY_RETAIN_IN_RECENTS", 0x00002000, Scope.ACTIVITY),
    ACTIVITY_TASK_ON_HOME("FLAG_ACTIVITY_TASK_ON_HOME", 0x00004000, Scope.ACTIVITY),
    ACTIVITY_CLEAR_TASK("FLAG_ACTIVITY_CLEAR_TASK", 0x00008000, Scope.ACTIVITY),
    ACTIVITY_NO_ANIMATION("FLAG_ACTIVITY_NO_ANIMATION", 0x00010000, Scope.ACTIVITY),
    ACTIVITY_REORDER_TO_FRONT("FLAG_ACTIVITY_REORDER_TO_FRONT", 0x00020000, Scope.ACTIVITY),
    ACTIVITY_NO_USER_ACTION("FLAG_ACTIVITY_NO_USER_ACTION", 0x00040000, Scope.ACTIVITY),
    ACTIVITY_NEW_DOCUMENT("FLAG_ACTIVITY_NEW_DOCUMENT", 0x00080000, Scope.ACTIVITY),
    ACTIVITY_RESET_TASK_IF_NEEDED("FLAG_ACTIVITY_RESET_TASK_IF_NEEDED", 0x00200000, Scope.ACTIVITY),
    ACTIVITY_EXCLUDE_FROM_RECENTS("FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS", 0x00800000, Scope.ACTIVITY),
    ACTIVITY_PREVIOUS_IS_TOP("FLAG_ACTIVITY_PREVIOUS_IS_TOP", 0x01000000, Scope.ACTIVITY),
    ACTIVITY_FORWARD_RESULT("FLAG_ACTIVITY_FORWARD_RESULT", 0x02000000, Scope.ACTIVITY),
    ACTIVITY_CLEAR_TOP("FLAG_ACTIVITY_CLEAR_TOP", 0x04000000, Scope.ACTIVITY),
    ACTIVITY_MULTIPLE_TASK("FLAG_ACTIVITY_MULTIPLE_TASK", 0x08000000, Scope.ACTIVITY),
    ACTIVITY_NEW_TASK("FLAG_ACTIVITY_NEW_TASK", 0x10000000, Scope.ACTIVITY),
    ACTIVITY_SINGLE_TOP("FLAG_ACTIVITY_SINGLE_TOP", 0x20000000, Scope.ACTIVITY),
    ACTIVITY_NO_HISTORY("FLAG_ACTIVITY_NO_HISTORY", 0x40000000, Scope.ACTIVITY),
    RECEIVER_NO_ABORT("FLAG_RECEIVER_NO_ABORT", 0x08000000, Scope.BROADCAST),
    RECEIVER_FOREGROUND("FLAG_RECEIVER_FOREGROUND", 0x10000000, Scope.BROADCAST),
    RECEIVER_REGISTERED_ONLY("FLAG_RECEIVER_REGISTERED_ONLY", 0x40000000, Scope.BROADCAST),
    ;

    /** Which deliveries a flag means something for. */
    public enum class Scope {
        ANY,
        ACTIVITY,
        BROADCAST,
    }

    /** True when this flag is meaningful for [mode]. */
    public fun appliesTo(mode: LaunchMode): Boolean =
        when (scope) {
            Scope.ANY -> true
            Scope.ACTIVITY -> mode == LaunchMode.START_ACTIVITY || mode == LaunchMode.START_ACTIVITY_FOR_RESULT
            Scope.BROADCAST -> mode == LaunchMode.SEND_BROADCAST
        }

    /** Companion helpers. */
    public companion object {
        /** The named flags set in [flags] for [mode], and any leftover bits with no name. */
        public fun decompose(
            flags: Int,
            mode: LaunchMode,
        ): Pair<List<IntentFlag>, Int> {
            val named = entries.filter { it.appliesTo(mode) && flags and it.value == it.value }
            val leftover = named.fold(flags) { acc, flag -> acc and flag.value.inv() }
            return named to leftover
        }
    }
}
