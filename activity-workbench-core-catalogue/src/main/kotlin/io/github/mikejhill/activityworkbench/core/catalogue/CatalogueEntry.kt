package io.github.mikejhill.activityworkbench.core.catalogue

import io.github.mikejhill.activityworkbench.core.intent.ComponentName
import io.github.mikejhill.activityworkbench.core.intent.Extra
import io.github.mikejhill.activityworkbench.core.intent.ExtraParseResult
import io.github.mikejhill.activityworkbench.core.intent.ExtraType
import io.github.mikejhill.activityworkbench.core.intent.IntentSpec
import io.github.mikejhill.activityworkbench.core.intent.LaunchMode

/** A known screen or action, contributed to the community catalogue. Built only through [CatalogueParser]. */
public data class CatalogueEntry(
    val id: String,
    val label: String,
    val description: String?,
    val action: String?,
    val component: ComponentName?,
    val data: String?,
    val type: String?,
    val categories: List<String>,
    val extras: List<CatalogueExtra>,
    val mode: LaunchMode,
    val oem: String,
    val minSdk: Int?,
    val maxSdk: Int?,
    val verified: Boolean,
    val tags: List<String>,
    val source: String,
) {
    /** True when the entry claims to work on [sdk] for a device made by [manufacturer]. */
    public fun appliesTo(
        sdk: Int,
        manufacturer: String,
    ): Boolean {
        val oemMatches = oem == AOSP || oem.equals(manufacturer, ignoreCase = true)
        return oemMatches && (minSdk == null || sdk >= minSdk) && (maxSdk == null || sdk <= maxSdk)
    }

    /** The intent to send, with each extra that has an example filled in. */
    public fun toIntentSpec(): IntentSpec =
        IntentSpec(
            action = action,
            data = data,
            type = type,
            categories = categories,
            component = component,
            extras =
                extras.mapNotNull { extra ->
                    val example = extra.example ?: return@mapNotNull null
                    (extra.type.parse(example) as? ExtraParseResult.Valid)?.let { Extra(extra.key, it.value) }
                },
        )

    /** Shared constants. */
    public companion object {
        /** The OEM id for entries from the Android Open Source Project, which apply to every device. */
        public const val AOSP: String = "aosp"
    }
}

/** An extra a catalogue entry documents. */
public data class CatalogueExtra(
    val key: String,
    val type: ExtraType,
    val description: String?,
    val required: Boolean,
    val example: String?,
)
