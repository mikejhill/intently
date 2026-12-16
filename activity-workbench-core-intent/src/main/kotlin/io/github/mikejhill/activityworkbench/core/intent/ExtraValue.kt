package io.github.mikejhill.activityworkbench.core.intent

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** One typed intent extra. */
@Serializable
public data class Extra(
    val key: String,
    val value: ExtraValue,
)

/** A typed extra value. Each subtype maps to exactly one [ExtraType]. */
@Serializable
public sealed interface ExtraValue {
    /** The type tag of this value. */
    public val type: ExtraType

    /** The value as the editor shows it; [ExtraType.parse] reads it back. */
    public fun displayText(): String

    /** A `String` extra. */
    @Serializable
    @SerialName("string")
    public data class StringValue(
        val value: String,
    ) : ExtraValue {
        override val type: ExtraType get() = ExtraType.STRING

        override fun displayText(): String = value
    }

    /** An `int` extra. */
    @Serializable
    @SerialName("int")
    public data class IntValue(
        val value: Int,
    ) : ExtraValue {
        override val type: ExtraType get() = ExtraType.INT

        override fun displayText(): String = value.toString()
    }

    /** A `long` extra. */
    @Serializable
    @SerialName("long")
    public data class LongValue(
        val value: Long,
    ) : ExtraValue {
        override val type: ExtraType get() = ExtraType.LONG

        override fun displayText(): String = value.toString()
    }

    /** A `boolean` extra. */
    @Serializable
    @SerialName("boolean")
    public data class BooleanValue(
        val value: Boolean,
    ) : ExtraValue {
        override val type: ExtraType get() = ExtraType.BOOLEAN

        override fun displayText(): String = value.toString()
    }

    /** A `float` extra. */
    @Serializable
    @SerialName("float")
    public data class FloatValue(
        val value: Float,
    ) : ExtraValue {
        override val type: ExtraType get() = ExtraType.FLOAT

        override fun displayText(): String = value.toString()
    }

    /** A `double` extra. */
    @Serializable
    @SerialName("double")
    public data class DoubleValue(
        val value: Double,
    ) : ExtraValue {
        override val type: ExtraType get() = ExtraType.DOUBLE

        override fun displayText(): String = value.toString()
    }

    /** A `Uri` extra, kept as its string form. */
    @Serializable
    @SerialName("uri")
    public data class UriValue(
        val value: String,
    ) : ExtraValue {
        override val type: ExtraType get() = ExtraType.URI

        override fun displayText(): String = value
    }

    /** A `String[]` extra. */
    @Serializable
    @SerialName("string_array")
    public data class StringArrayValue(
        val value: List<String>,
    ) : ExtraValue {
        override val type: ExtraType get() = ExtraType.STRING_ARRAY

        override fun displayText(): String = value.joinToString(",") { it.replace("\\", "\\\\").replace(",", "\\,") }
    }

    /** A `byte` extra (read from intent URIs; rarely typed by hand). */
    @Serializable
    @SerialName("byte")
    public data class ByteValue(
        val value: Byte,
    ) : ExtraValue {
        override val type: ExtraType get() = ExtraType.BYTE

        override fun displayText(): String = value.toString()
    }

    /** A `short` extra. */
    @Serializable
    @SerialName("short")
    public data class ShortValue(
        val value: Short,
    ) : ExtraValue {
        override val type: ExtraType get() = ExtraType.SHORT

        override fun displayText(): String = value.toString()
    }

    /** A `char` extra. */
    @Serializable
    @SerialName("char")
    public data class CharValue(
        val value: Char,
    ) : ExtraValue {
        override val type: ExtraType get() = ExtraType.CHAR

        override fun displayText(): String = value.toString()
    }
}
