package io.github.mikejhill.activityworkbench.core.intent

/**
 * Builds the `am` command (and its `adb shell` wrapper) that sends an [IntentSpec] from a
 * computer, so anything found on the phone can be reproduced in scripts.
 */
public object AmCommand {
    /** Renders [spec] for [mode]. Extras `am` has no option for are listed in [AmRendering.omitted]. */
    public fun render(
        spec: IntentSpec,
        mode: LaunchMode,
    ): AmRendering {
        val args = mutableListOf("am", subcommand(mode))
        if (mode == LaunchMode.START_ACTIVITY_FOR_RESULT) args += "-W"
        spec.action?.let { args += listOf("-a", it) }
        spec.data?.let { args += listOf("-d", it) }
        spec.type?.let { args += listOf("-t", it) }
        spec.categories.forEach { args += listOf("-c", it) }
        spec.component?.let { args += listOf("-n", it.flattenToShortString()) }
        spec.packageName?.let { args += listOf("-p", it) }
        if (spec.flags != 0) args += listOf("-f", "0x" + Integer.toHexString(spec.flags))
        val omitted = mutableListOf<String>()
        for (extra in spec.extras) {
            val option = option(extra.value)
            if (option == null) {
                omitted += extra.key
            } else {
                args += listOf(option, extra.key, extra.value.displayText())
            }
        }
        val am = args.joinToString(" ") { ShellQuoting.quote(it) }
        return AmRendering(am, "adb shell \"${ShellQuoting.escapeForDoubleQuotes(am)}\"", omitted)
    }

    /** The `am` subcommand for [mode]. */
    public fun subcommand(mode: LaunchMode): String =
        when (mode) {
            LaunchMode.START_ACTIVITY, LaunchMode.START_ACTIVITY_FOR_RESULT -> "start"
            LaunchMode.SEND_BROADCAST -> "broadcast"
            LaunchMode.START_SERVICE -> "start-service"
        }

    private fun option(value: ExtraValue): String? =
        when (value) {
            is ExtraValue.StringValue -> "--es"
            is ExtraValue.BooleanValue -> "--ez"
            is ExtraValue.IntValue -> "--ei"
            is ExtraValue.LongValue -> "--el"
            is ExtraValue.FloatValue -> "--ef"
            is ExtraValue.DoubleValue -> "--ed"
            is ExtraValue.UriValue -> "--eu"
            is ExtraValue.StringArrayValue -> "--esa"
            is ExtraValue.ByteValue, is ExtraValue.ShortValue, is ExtraValue.CharValue -> null
        }
}

/** An `am` command line, the same wrapped in `adb shell "…"`, and the extras that were left out. */
public data class AmRendering(
    val amCommand: String,
    val adbCommand: String,
    val omitted: List<String>,
)
