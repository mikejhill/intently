package io.github.mikejhill.activityworkbench.core.intent

import kotlinx.serialization.Serializable

/**
 * A platform-independent description of an Android intent: everything the editor can set,
 * everything a saved launch stores, and the input to the URI and `adb` exporters.
 */
@Serializable
public data class IntentSpec(
    val action: String? = null,
    val data: String? = null,
    val type: String? = null,
    val categories: List<String> = emptyList(),
    val component: ComponentName? = null,
    val packageName: String? = null,
    val flags: Int = 0,
    val extras: List<Extra> = emptyList(),
) {
    /** True when nothing would identify a target: no action, data, type, component or package. */
    public val isEmpty: Boolean
        get() = action == null && data == null && type == null && component == null && packageName == null

    /** True when the intent names its target component or package. */
    public val isExplicit: Boolean
        get() = component != null || packageName != null

    /** Problems that stop this intent from being sent in [mode]; empty when it can be sent. */
    public fun problems(mode: LaunchMode): List<String> =
        buildList {
            if (isEmpty) add("Set an action, data URI, MIME type or component.")
            if (mode == LaunchMode.START_SERVICE && !isExplicit) {
                add("Services need an explicit component or package (Android rejects implicit service intents).")
            }
            val duplicateKeys = extras.groupBy { it.key }.filterValues { it.size > 1 }.keys
            duplicateKeys.forEach { add("Extra \"$it\" is set more than once.") }
            if (extras.any { it.key.isBlank() }) add("Every extra needs a key.")
        }

    /** A short human-readable name: the component's class, else the action, else the data. */
    public fun summary(): String =
        component?.className?.substringAfterLast('.')
            ?: action?.substringAfterLast('.')
            ?: data
            ?: packageName
            ?: "Empty intent"
}
