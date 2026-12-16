package io.github.mikejhill.activityworkbench.feature.editor

import io.github.mikejhill.activityworkbench.core.intent.ComponentName
import io.github.mikejhill.activityworkbench.core.intent.Extra
import io.github.mikejhill.activityworkbench.core.intent.ExtraParseResult
import io.github.mikejhill.activityworkbench.core.intent.ExtraType
import io.github.mikejhill.activityworkbench.core.intent.IntentSpec
import io.github.mikejhill.activityworkbench.core.intent.LaunchMode

/** One extra as typed in the editor; [text] is parsed as [type] only when the intent is built. */
public data class ExtraField(
    val id: Long,
    val key: String,
    val type: ExtraType,
    val text: String,
)

/** The editor's fields exactly as typed. Blank fields mean "not set". */
public data class EditorForm(
    val action: String = "",
    val data: String = "",
    val type: String = "",
    val categories: List<String> = emptyList(),
    val component: String = "",
    val packageName: String = "",
    val flags: Int = 0,
    val extras: List<ExtraField> = emptyList(),
    val mode: LaunchMode = LaunchMode.START_ACTIVITY,
) {
    /** Builds the intent, or reports each field that does not parse. */
    public fun build(): FormResult {
        val errors = mutableMapOf<String, String>()
        val component =
            component.trim().takeIf { it.isNotEmpty() }?.let { text ->
                ComponentName.unflatten(text).also {
                    if (it ==
                        null
                    ) {
                        errors[COMPONENT_FIELD] = "Use package/Class or package/.Class."
                    }
                }
            }
        val extras =
            extras.mapNotNull { field ->
                when (val parsed = field.type.parse(field.text)) {
                    is ExtraParseResult.Valid -> {
                        Extra(field.key.trim(), parsed.value)
                    }

                    is ExtraParseResult.Invalid -> {
                        errors[extraField(field.id)] = parsed.problem
                        null
                    }
                }
            }
        if (errors.isNotEmpty()) return FormResult.Invalid(errors)
        val spec =
            IntentSpec(
                action = action.trim().ifEmpty { null },
                data = data.trim().ifEmpty { null },
                type = type.trim().ifEmpty { null },
                categories = categories,
                component = component,
                packageName = packageName.trim().ifEmpty { null },
                flags = flags,
                extras = extras,
            )
        return FormResult.Valid(spec, spec.problems(mode))
    }

    /** Field names used as error keys. */
    public companion object {
        /** Error key of the component field. */
        public const val COMPONENT_FIELD: String = "component"

        /** Error key of the extra with [id]. */
        public fun extraField(id: Long): String = "extra-$id"

        /** The form showing [spec], sent as [mode]. Extra ids start at [firstId]. */
        public fun from(
            spec: IntentSpec,
            mode: LaunchMode,
            firstId: Long = 0,
        ): EditorForm =
            EditorForm(
                action = spec.action.orEmpty(),
                data = spec.data.orEmpty(),
                type = spec.type.orEmpty(),
                categories = spec.categories,
                component = spec.component?.flattenToShortString().orEmpty(),
                packageName = spec.packageName.orEmpty(),
                flags = spec.flags,
                extras =
                    spec.extras.mapIndexed { i, extra ->
                        ExtraField(firstId + i, extra.key, extra.value.type, extra.value.displayText())
                    },
                mode = mode,
            )
    }
}

/** The outcome of building an intent from the form. */
public sealed interface FormResult {
    /** The form parsed. [problems] stop it from being sent in the chosen mode. */
    public data class Valid(
        val spec: IntentSpec,
        val problems: List<String>,
    ) : FormResult

    /** Some fields did not parse; [errors] maps field keys to messages. */
    public data class Invalid(
        val errors: Map<String, String>,
    ) : FormResult
}
