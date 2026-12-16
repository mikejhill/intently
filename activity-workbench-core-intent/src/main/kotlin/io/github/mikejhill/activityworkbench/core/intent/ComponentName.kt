package io.github.mikejhill.activityworkbench.core.intent

import kotlinx.serialization.Serializable

/** A fully qualified app component: the package that ships it and its class name. */
@Serializable
public data class ComponentName(
    val packageName: String,
    val className: String,
) {
    init {
        require(packageName.isNotBlank()) { "Package name is blank." }
        require(className.isNotBlank()) { "Class name is blank." }
    }

    /** `pkg/.Cls` when the class lives under the package, otherwise `pkg/full.Cls`, as Android prints it. */
    public fun flattenToShortString(): String {
        val shortClass =
            if (className.startsWith("$packageName.")) className.substring(packageName.length) else className
        return "$packageName/$shortClass"
    }

    /** Companion helpers. */
    public companion object {
        /** Parses `pkg/Cls` or `pkg/.Cls`; returns null for anything else. */
        public fun unflatten(text: String): ComponentName? {
            val slash = text.indexOf('/')
            if (slash <= 0 || slash == text.length - 1) return null
            val pkg = text.substring(0, slash)
            val cls = text.substring(slash + 1)
            return ComponentName(pkg, if (cls.startsWith(".")) pkg + cls else cls)
        }
    }
}
