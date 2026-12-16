package io.github.mikejhill.activityworkbench.core.intent

/** Percent-encoding with the same rules as `android.net.Uri.encode`. */
internal object UriEncoding {
    private const val HEX = "0123456789ABCDEF"
    private const val UNRESERVED = "_-!.~'()*"
    private const val HIGH_NIBBLE_SHIFT = 4
    private const val NIBBLE_MASK = 0x0F
    private const val BYTE_MASK = 0xFF
    private const val HEX_RADIX = 16
    private const val ESCAPE_LENGTH = 3

    /** Encodes everything except letters, digits, `_-!.~'()*` and the characters in [allow]. */
    fun encode(
        text: String,
        allow: String = "",
    ): String {
        val out = StringBuilder(text.length)
        for (c in text) {
            if (c.isAsciiLetterOrDigit() || c in UNRESERVED || c in allow) {
                out.append(c)
            } else {
                for (b in c.toString().toByteArray(Charsets.UTF_8)) {
                    val v = b.toInt() and BYTE_MASK
                    out.append('%').append(HEX[v shr HIGH_NIBBLE_SHIFT]).append(HEX[v and NIBBLE_MASK])
                }
            }
        }
        return out.toString()
    }

    /** Decodes `%XX` sequences as UTF-8. Malformed escapes are kept literally, as Android does. */
    fun decode(text: String): String {
        if ('%' !in text) return text
        val bytes = java.io.ByteArrayOutputStream(text.length)
        var i = 0
        while (i < text.length) {
            val c = text[i]
            val hi = if (c == '%') text.getOrNull(i + 1)?.digitToIntOrNull(HEX_RADIX) else null
            val lo = if (hi != null) text.getOrNull(i + 2)?.digitToIntOrNull(HEX_RADIX) else null
            if (hi != null && lo != null) {
                bytes.write((hi shl HIGH_NIBBLE_SHIFT) or lo)
                i += ESCAPE_LENGTH
            } else {
                bytes.write(c.toString().toByteArray(Charsets.UTF_8))
                i += 1
            }
        }
        return bytes.toString(Charsets.UTF_8)
    }

    private fun Char.isAsciiLetterOrDigit(): Boolean = this in 'a'..'z' || this in 'A'..'Z' || this in '0'..'9'
}
