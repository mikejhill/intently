package io.github.mikejhill.activityworkbench.feature.editor

import io.github.mikejhill.activityworkbench.core.intent.AmCommandParser
import io.github.mikejhill.activityworkbench.core.intent.IntentSpec
import io.github.mikejhill.activityworkbench.core.intent.IntentSpecJson
import io.github.mikejhill.activityworkbench.core.intent.IntentUriCodec
import io.github.mikejhill.activityworkbench.core.intent.LaunchMode

/** Reads pasted text as an `adb`/`am` command, intent JSON, or an intent URI. */
public object IntentImport {
    /** What was imported. */
    public data class Imported(
        val spec: IntentSpec,
        val mode: LaunchMode?,
        val warnings: List<String>,
    )

    /**
     * Parses [text].
     *
     * @throws IllegalArgumentException with a readable message when nothing can read it.
     */
    public fun parse(text: String): Imported {
        val trimmed = text.trim()
        require(trimmed.isNotEmpty()) { "Paste an intent URI, an adb or am command, or intent JSON." }
        return when {
            trimmed.startsWith("adb ") || trimmed.startsWith("am ") -> {
                val parsed = AmCommandParser.parse(trimmed)
                Imported(parsed.spec, parsed.mode, parsed.warnings)
            }

            trimmed.startsWith("{") -> {
                Imported(IntentSpecJson.decode(trimmed), null, emptyList())
            }

            else -> {
                Imported(IntentUriCodec.decode(trimmed), null, emptyList())
            }
        }
    }
}
