package io.github.mikejhill.activityworkbench.core.intent

/**
 * Reads and writes the `intent:` URI form produced by `Intent.toUri(Intent.URI_INTENT_SCHEME)`
 * and read by `Intent.parseUri`. Implemented without the Android framework so it can be tested
 * on the JVM and used by automation tools.
 */
public object IntentUriCodec {
    private const val FRAGMENT_START = "#Intent;"
    private const val INTENT_SCHEME = "intent:"
    private const val VIEW_ACTION = "android.intent.action.VIEW"
    private const val SCHEME_PUNCTUATION = ".-+"

    /** Encodes [spec]. Extras with no intent-URI form (URI and string array) are listed in [IntentUri.omitted]. */
    public fun encode(spec: IntentSpec): IntentUri {
        val out = StringBuilder()
        var scheme: String? = null
        val data = spec.data
        if (data != null) {
            val colon = schemeEnd(data)
            if (colon > 0) {
                scheme = data.substring(0, colon)
                out.append(INTENT_SCHEME).append(data.substring(colon + 1))
            } else {
                out.append(data)
            }
        } else {
            out.append(INTENT_SCHEME)
        }
        out.append(FRAGMENT_START)
        scheme?.let { out.append("scheme=").append(UriEncoding.encode(it)).append(';') }
        spec.action?.let { out.append("action=").append(UriEncoding.encode(it)).append(';') }
        spec.categories.forEach { out.append("category=").append(UriEncoding.encode(it)).append(';') }
        spec.type?.let { out.append("type=").append(UriEncoding.encode(it, "/")).append(';') }
        if (spec.flags != 0) out.append("launchFlags=0x").append(Integer.toHexString(spec.flags)).append(';')
        spec.packageName?.let { out.append("package=").append(UriEncoding.encode(it)).append(';') }
        spec.component?.let {
            out.append("component=").append(UriEncoding.encode(it.flattenToShortString(), "/")).append(';')
        }
        val omitted = mutableListOf<String>()
        for (extra in spec.extras) {
            val prefix = uriPrefix(extra.value)
            if (prefix == null) {
                omitted += extra.key
                continue
            }
            out
                .append(prefix)
                .append('.')
                .append(UriEncoding.encode(extra.key))
                .append('=')
                .append(UriEncoding.encode(extra.value.displayText()))
                .append(';')
        }
        out.append("end")
        return IntentUri(out.toString(), omitted)
    }

    /**
     * Decodes an `intent:` URI (or any URI with an `#Intent;` fragment). A URI without that
     * fragment becomes a VIEW intent for it, as `Intent.parseUri` does.
     *
     * @throws IntentUriException when the fragment is malformed.
     */
    public fun decode(uri: String): IntentSpec {
        val text = uri.trim()
        val hash = text.lastIndexOf('#')
        if (hash < 0 || !text.startsWith(FRAGMENT_START, hash)) {
            if (text.isEmpty()) throw IntentUriException("The URI is empty.")
            return IntentSpec(action = VIEW_ACTION, data = text)
        }
        val fields = parseFragment(text, hash + FRAGMENT_START.length)
        var data: String? = text.substring(0, hash)
        if (data != null && data.startsWith(INTENT_SCHEME)) {
            data = data.substring(INTENT_SCHEME.length)
            fields.scheme?.let { data = "$it:$data" }
        }
        return IntentSpec(
            action = fields.action,
            data = data?.takeIf { it.isNotEmpty() },
            type = fields.type,
            categories = fields.categories,
            component = fields.component,
            packageName = fields.packageName,
            flags = fields.flags,
            extras = fields.extras,
        )
    }

    private class Fields {
        var scheme: String? = null
        var action: String? = null
        var type: String? = null
        val categories = mutableListOf<String>()
        var component: ComponentName? = null
        var packageName: String? = null
        var flags = 0
        val extras = mutableListOf<Extra>()
    }

    private fun parseFragment(
        text: String,
        start: Int,
    ): Fields {
        val fields = Fields()
        var i = start
        var ended = false
        while (i < text.length) {
            val semi = text.indexOf(';', i)
            val entry = if (semi < 0) text.substring(i) else text.substring(i, semi)
            i = if (semi < 0) text.length else semi + 1
            if (entry == "end") {
                ended = true
                break
            }
            val eq = entry.indexOf('=')
            if (eq <= 0) throw IntentUriException("Malformed entry \"$entry\" in the intent fragment.")
            applyField(fields, entry.substring(0, eq), UriEncoding.decode(entry.substring(eq + 1)))
        }
        if (!ended) throw IntentUriException("The intent fragment has no closing \"end\".")
        return fields
    }

    private fun applyField(
        fields: Fields,
        key: String,
        value: String,
    ) {
        when (key) {
            "scheme" -> {
                fields.scheme = value
            }

            "action" -> {
                fields.action = value
            }

            "category" -> {
                fields.categories += value
            }

            "type" -> {
                fields.type = value
            }

            "launchFlags" -> {
                fields.flags = parseFlags(value)
            }

            "package" -> {
                fields.packageName = value
            }

            "component" -> {
                fields.component = ComponentName.unflatten(value)
                    ?: throw IntentUriException("\"$value\" is not a component name.")
            }

            else -> {
                if (key.length > 2 && key[1] == '.') {
                    fields.extras += Extra(UriEncoding.decode(key.substring(2)), extraValue(key[0], value))
                }
            }
            // Other keys (sel, sourceBounds, identifier, flags) are not modelled and are skipped.
        }
    }

    private fun parseFlags(value: String): Int =
        try {
            java.lang.Long
                .decode(value)
                .toInt()
        } catch (e: NumberFormatException) {
            throw IntentUriException("\"$value\" is not a flags value.", e)
        }

    private fun extraValue(
        prefix: Char,
        value: String,
    ): ExtraValue =
        try {
            when (prefix) {
                'S' -> ExtraValue.StringValue(value)
                'B' -> ExtraValue.BooleanValue(value.toBooleanStrict())
                'b' -> ExtraValue.ByteValue(value.toByte())
                'c' -> ExtraValue.CharValue(value.single())
                'd' -> ExtraValue.DoubleValue(value.toDouble())
                'f' -> ExtraValue.FloatValue(value.toFloat())
                'i' -> ExtraValue.IntValue(value.toInt())
                'l' -> ExtraValue.LongValue(value.toLong())
                's' -> ExtraValue.ShortValue(value.toShort())
                else -> throw IntentUriException("Unknown extra type \"$prefix\".")
            }
        } catch (e: IllegalArgumentException) {
            throw IntentUriException("\"$value\" is not a valid value for extra type \"$prefix\".", e)
        } catch (e: NoSuchElementException) {
            throw IntentUriException("\"$value\" is not a single character.", e)
        }

    private fun uriPrefix(value: ExtraValue): Char? =
        when (value) {
            is ExtraValue.StringValue -> 'S'
            is ExtraValue.BooleanValue -> 'B'
            is ExtraValue.ByteValue -> 'b'
            is ExtraValue.CharValue -> 'c'
            is ExtraValue.DoubleValue -> 'd'
            is ExtraValue.FloatValue -> 'f'
            is ExtraValue.IntValue -> 'i'
            is ExtraValue.LongValue -> 'l'
            is ExtraValue.ShortValue -> 's'
            is ExtraValue.UriValue, is ExtraValue.StringArrayValue -> null
        }

    /** Index of the colon ending a URI scheme (letters, digits, `.`, `-`, `+`), or -1. */
    private fun schemeEnd(data: String): Int {
        for ((i, c) in data.withIndex()) {
            if (c.isLetterOrDigit() || c in SCHEME_PUNCTUATION) continue
            return if (c == ':' && i > 0) i else -1
        }
        return -1
    }
}

/** An encoded intent URI and the keys of extras it could not carry. */
public data class IntentUri(
    val uri: String,
    val omitted: List<String>,
)

/** The text is not a valid intent URI. */
public class IntentUriException(
    message: String,
    cause: Throwable? = null,
) : IllegalArgumentException(message, cause)
