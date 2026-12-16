package io.github.mikejhill.activityworkbench.platform.launcher

import android.content.Intent
import android.os.Bundle
import androidx.core.net.toUri
import io.github.mikejhill.activityworkbench.core.intent.Extra
import io.github.mikejhill.activityworkbench.core.intent.ExtraValue
import io.github.mikejhill.activityworkbench.core.intent.IntentSpec
import android.content.ComponentName as AndroidComponentName

/** Converts between [IntentSpec] and the framework [Intent]. */
public object AndroidIntents {
    /** The framework intent for [spec]. */
    public fun toIntent(spec: IntentSpec): Intent =
        Intent().apply {
            spec.action?.let { action = it }
            val data = spec.data?.toUri()
            when {
                data != null && spec.type != null -> setDataAndType(data, spec.type)
                data != null -> setData(data)
                spec.type != null -> setType(spec.type)
            }
            spec.categories.forEach { addCategory(it) }
            spec.component?.let { component = AndroidComponentName(it.packageName, it.className) }
            spec.packageName?.let { setPackage(it) }
            flags = spec.flags
            spec.extras.forEach { putExtra(this, it) }
        }

    private fun putExtra(
        intent: Intent,
        extra: Extra,
    ) {
        val key = extra.key
        when (val v = extra.value) {
            is ExtraValue.StringValue -> intent.putExtra(key, v.value)
            is ExtraValue.IntValue -> intent.putExtra(key, v.value)
            is ExtraValue.LongValue -> intent.putExtra(key, v.value)
            is ExtraValue.BooleanValue -> intent.putExtra(key, v.value)
            is ExtraValue.FloatValue -> intent.putExtra(key, v.value)
            is ExtraValue.DoubleValue -> intent.putExtra(key, v.value)
            is ExtraValue.UriValue -> intent.putExtra(key, v.value.toUri())
            is ExtraValue.StringArrayValue -> intent.putExtra(key, v.value.toTypedArray())
            is ExtraValue.ByteValue -> intent.putExtra(key, v.value)
            is ExtraValue.ShortValue -> intent.putExtra(key, v.value)
            is ExtraValue.CharValue -> intent.putExtra(key, v.value)
        }
    }

    /** Every entry of [extras] as key and printable value, sorted by key. */
    public fun describe(extras: Bundle?): List<Pair<String, String>> {
        if (extras == null) return emptyList()
        return extras.keySet().sorted().map { key ->
            @Suppress("DEPRECATION") // Untyped access is the point: results carry arbitrary types.
            val value = runCatching { extras.get(key) }.getOrNull()
            key to printable(value)
        }
    }

    private fun printable(value: Any?): String =
        when (value) {
            null -> "null"
            is Array<*> -> value.joinToString(prefix = "[", postfix = "]")
            is IntArray -> value.joinToString(prefix = "[", postfix = "]")
            is LongArray -> value.joinToString(prefix = "[", postfix = "]")
            is FloatArray -> value.joinToString(prefix = "[", postfix = "]")
            is DoubleArray -> value.joinToString(prefix = "[", postfix = "]")
            is BooleanArray -> value.joinToString(prefix = "[", postfix = "]")
            is ByteArray -> "${value.size} bytes"
            is Bundle -> describe(value).joinToString(prefix = "{", postfix = "}") { "${it.first}=${it.second}" }
            else -> "$value (${value.javaClass.simpleName})"
        }
}
