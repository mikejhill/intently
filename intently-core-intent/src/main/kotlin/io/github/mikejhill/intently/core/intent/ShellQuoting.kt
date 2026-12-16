package io.github.mikejhill.activityworkbench.core.intent

/** POSIX shell quoting and tokenizing for `am` command lines. */
internal object ShellQuoting {
    private val SAFE = Regex("[A-Za-z0-9_./:=@%+,-]+")
    private const val DOUBLE_QUOTE_SPECIALS = "\\\"$`"

    /** Quotes [word] for a POSIX shell, leaving it bare when it needs no quoting. */
    fun quote(word: String): String = if (SAFE.matches(word)) word else "'" + word.replace("'", "'\\''") + "'"

    /** Escapes the characters that stay special inside double quotes: `\`, `"`, `$` and backtick. */
    fun escapeForDoubleQuotes(text: String): String =
        buildString {
            for (c in text) {
                if (c in DOUBLE_QUOTE_SPECIALS) append('\\')
                append(c)
            }
        }

    /**
     * Splits [line] into words as a POSIX shell would: single quotes are literal, double quotes
     * honour backslash escapes, and a bare backslash escapes the next character.
     *
     * @throws IllegalArgumentException on an unterminated quote.
     */
    fun tokenize(line: String): List<String> {
        val words = mutableListOf<String>()
        val current = StringBuilder()
        var inWord = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c.isWhitespace() -> {
                    if (inWord) words += current.toString()
                    current.clear()
                    inWord = false
                }

                c == '\'' -> {
                    val close = line.indexOf('\'', i + 1)
                    require(close >= 0) { "Unterminated single quote." }
                    current.append(line, i + 1, close)
                    i = close
                    inWord = true
                }

                c == '"' -> {
                    i = readDoubleQuoted(line, i + 1, current)
                    inWord = true
                }

                c == '\\' && i + 1 < line.length -> {
                    current.append(line[i + 1])
                    i++
                    inWord = true
                }

                else -> {
                    current.append(c)
                    inWord = true
                }
            }
            i++
        }
        if (inWord) words += current.toString()
        return words
    }

    /** Reads a double-quoted run starting at [start]; returns the index of the closing quote. */
    private fun readDoubleQuoted(
        line: String,
        start: Int,
        out: StringBuilder,
    ): Int {
        var i = start
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' -> {
                    return i
                }

                c == '\\' && i + 1 < line.length && line[i + 1] in "\\\"$`" -> {
                    out.append(line[i + 1])
                    i++
                }

                else -> {
                    out.append(c)
                }
            }
            i++
        }
        throw IllegalArgumentException("Unterminated double quote.")
    }
}
