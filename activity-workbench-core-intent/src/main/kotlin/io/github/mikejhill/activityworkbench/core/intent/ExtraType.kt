package io.github.mikejhill.activityworkbench.core.intent

/** The extra types the workbench can type, store and send. [id] is the stable name used in JSON. */
public enum class ExtraType(
    public val id: String,
    public val label: String,
) {
    STRING("string", "String"),
    INT("int", "Int"),
    LONG("long", "Long"),
    BOOLEAN("boolean", "Boolean"),
    FLOAT("float", "Float"),
    DOUBLE("double", "Double"),
    URI("uri", "URI"),
    STRING_ARRAY("string_array", "String Array"),
    BYTE("byte", "Byte"),
    SHORT("short", "Short"),
    CHAR("char", "Char"),
    ;

    /** Reads [text] as a value of this type, or explains why it cannot. */
    public fun parse(text: String): ExtraParseResult {
        val trimmed = text.trim()
        val value: ExtraValue? =
            when (this) {
                STRING -> ExtraValue.StringValue(text)
                INT -> trimmed.toIntOrNull()?.let(ExtraValue::IntValue)
                LONG -> trimmed.removeSuffix("L").toLongOrNull()?.let(ExtraValue::LongValue)
                BOOLEAN -> parseBoolean(trimmed)?.let(ExtraValue::BooleanValue)
                FLOAT -> trimmed.toFloatOrNull()?.takeIf { it.isFinite() }?.let(ExtraValue::FloatValue)
                DOUBLE -> trimmed.toDoubleOrNull()?.takeIf { it.isFinite() }?.let(ExtraValue::DoubleValue)
                URI -> trimmed.takeIf { it.isNotEmpty() && ':' in it }?.let(ExtraValue::UriValue)
                STRING_ARRAY -> ExtraValue.StringArrayValue(splitEscaped(text))
                BYTE -> trimmed.toByteOrNull()?.let(ExtraValue::ByteValue)
                SHORT -> trimmed.toShortOrNull()?.let(ExtraValue::ShortValue)
                CHAR -> text.singleOrNull()?.let(ExtraValue::CharValue)
            }
        return if (value != null) ExtraParseResult.Valid(value) else ExtraParseResult.Invalid(problemFor(text))
    }

    private fun problemFor(text: String): String =
        when (this) {
            URI -> "\"$text\" is not a URI: it needs a scheme, such as content: or https:."
            BOOLEAN -> "\"$text\" is not a boolean: use true or false."
            CHAR -> "\"$text\" is not a single character."
            else -> "\"$text\" is not a valid $label."
        }

    /** Companion helpers. */
    public companion object {
        /** The type with JSON name [id], or null. */
        public fun fromId(id: String): ExtraType? = entries.firstOrNull { it.id == id }

        private fun parseBoolean(text: String): Boolean? =
            when (text.lowercase()) {
                "true", "1", "yes" -> true
                "false", "0", "no" -> false
                else -> null
            }

        /** Splits on commas not escaped with a backslash; `\\` is a literal backslash. */
        internal fun splitEscaped(text: String): List<String> {
            if (text.isEmpty()) return emptyList()
            val parts = mutableListOf<String>()
            val current = StringBuilder()
            var escaping = false
            for (c in text) {
                when {
                    escaping -> {
                        current.append(c)
                        escaping = false
                    }

                    c == '\\' -> {
                        escaping = true
                    }

                    c == ',' -> {
                        parts += current.toString()
                        current.clear()
                    }

                    else -> {
                        current.append(c)
                    }
                }
            }
            if (escaping) current.append('\\')
            parts += current.toString()
            return parts
        }
    }
}

/** The outcome of reading typed text as an extra value. */
public sealed interface ExtraParseResult {
    /** The text was a valid value. */
    public data class Valid(
        val value: ExtraValue,
    ) : ExtraParseResult

    /** The text was not valid; [problem] says why in a sentence. */
    public data class Invalid(
        val problem: String,
    ) : ExtraParseResult
}
