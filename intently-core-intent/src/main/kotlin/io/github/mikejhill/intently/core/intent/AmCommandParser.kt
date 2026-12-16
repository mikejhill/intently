package io.github.mikejhill.activityworkbench.core.intent

/**
 * Reads an `am start` / `am broadcast` / `am start-service` command, with or without an
 * `adb shell` prefix, into an [IntentSpec]. Options that do not describe the intent (such as
 * `-W` or `--user`) are skipped and reported.
 */
public object AmCommandParser {
    private val VALUE_OPTIONS_IGNORED =
        setOf(
            "--user",
            "-P",
            "--start-profiler",
            "--sampling",
            "--attach-agent",
            "--display",
            "--windowingMode",
            "--activityType",
            "--task",
            "--receiver-permission",
            "-r",
        )

    private val VALUE_SETTERS: Map<String, State.(String) -> Unit> =
        mapOf(
            "-a" to { action = it },
            "-d" to { data = it },
            "-t" to { type = it },
            "-c" to { categories += it },
            "-n" to {
                component =
                    ComponentName.unflatten(it) ?: throw IllegalArgumentException("\"$it\" is not a component name.")
            },
            "-p" to { packageName = it },
            "-f" to {
                flags = flags or
                    java.lang.Long
                        .decode(it)
                        .toInt()
            },
        )

    /** An extra option takes three words: the option, the key, and the value. */
    private const val EXTRA_OPTION_WORDS = 3

    private val EXTRA_OPTIONS: Map<String, ExtraType> =
        mapOf(
            "-e" to ExtraType.STRING,
            "--es" to ExtraType.STRING,
            "--ez" to ExtraType.BOOLEAN,
            "--ei" to ExtraType.INT,
            "--el" to ExtraType.LONG,
            "--ef" to ExtraType.FLOAT,
            "--ed" to ExtraType.DOUBLE,
            "--eu" to ExtraType.URI,
            "--esa" to ExtraType.STRING_ARRAY,
        )

    @Suppress("MagicNumber") // Android's published flag constants.
    private val NAMED_FLAGS =
        mapOf(
            "--grant-read-uri-permission" to 0x00000001,
            "--grant-write-uri-permission" to 0x00000002,
            "--debug-log-resolution" to 0x00000008,
            "--exclude-stopped-packages" to 0x00000010,
            "--include-stopped-packages" to 0x00000020,
            "--activity-clear-task" to 0x00008000,
            "--activity-task-on-home" to 0x00004000,
            "--activity-no-animation" to 0x00010000,
            "--activity-reorder-to-front" to 0x00020000,
            "--activity-no-user-action" to 0x00040000,
            "--activity-clear-when-task-reset" to 0x00080000,
            "--activity-launched-from-history" to 0x00100000,
            "--activity-reset-task-if-needed" to 0x00200000,
            "--activity-brought-to-front" to 0x00400000,
            "--activity-exclude-from-recents" to 0x00800000,
            "--activity-previous-is-top" to 0x01000000,
            "--activity-clear-top" to 0x04000000,
            "--activity-multiple-task" to 0x08000000,
            "--activity-single-top" to 0x20000000,
            "--activity-no-history" to 0x40000000,
            "--receiver-no-abort" to 0x08000000,
            "--receiver-foreground" to 0x10000000,
            "--receiver-registered-only" to 0x40000000,
        )

    /**
     * Parses [command].
     *
     * @throws IllegalArgumentException when it is not an `am` intent command or an option is malformed.
     */
    public fun parse(command: String): AmParse {
        val words = commandWords(command)
        require(words.isNotEmpty()) { "Enter an am start, am broadcast or am start-service command." }
        val mode =
            when (words.first()) {
                "start", "start-activity" -> LaunchMode.START_ACTIVITY
                "broadcast" -> LaunchMode.SEND_BROADCAST
                "start-service", "startservice", "start-foreground-service" -> LaunchMode.START_SERVICE
                else -> throw IllegalArgumentException("\"${words.first()}\" is not an am intent command.")
            }
        val state = State()
        var i = 1
        while (i < words.size) {
            i = state.consume(words, i)
        }
        return AmParse(state.toSpec(), mode, state.warnings)
    }

    /** Strips `adb [-s serial] shell` and `am`, re-splitting a single quoted command if needed. */
    private fun commandWords(command: String): List<String> {
        var words = ShellQuoting.tokenize(command.trim())
        if (words.firstOrNull() == "adb") {
            val shell = words.indexOf("shell")
            require(shell > 0) { "An adb command needs \"shell\"." }
            words = words.drop(shell + 1)
            if (words.size == 1 && ' ' in words[0]) words = ShellQuoting.tokenize(words[0])
        }
        if (words.firstOrNull() == "am") words = words.drop(1)
        return words
    }

    private class State {
        var action: String? = null
        var data: String? = null
        var type: String? = null
        val categories = mutableListOf<String>()
        var component: ComponentName? = null
        var packageName: String? = null
        var flags = 0
        val extras = mutableListOf<Extra>()
        val warnings = mutableListOf<String>()

        fun toSpec() = IntentSpec(action, data, type, categories, component, packageName, flags, extras)

        /** Consumes the option at [i]; returns the index after it. */
        fun consume(
            words: List<String>,
            i: Int,
        ): Int {
            val word = words[i]
            val setter = VALUE_SETTERS[word]
            val extraType = EXTRA_OPTIONS[word]
            return when {
                setter != null -> {
                    setter(this, arg(words, i, 1))
                    i + 2
                }

                extraType != null -> {
                    extras += typed(arg(words, i, 1), extraType, arg(words, i, 2))
                    i + EXTRA_OPTION_WORDS
                }

                word == "--esn" -> {
                    warnings += "Null extra \"${arg(words, i, 1)}\" was skipped."
                    i + 2
                }

                word in NAMED_FLAGS -> {
                    flags = flags or NAMED_FLAGS.getValue(word)
                    i + 1
                }

                word in VALUE_OPTIONS_IGNORED -> {
                    warnings += "Option $word was skipped."
                    i + 2
                }

                word.startsWith("-") -> {
                    warnings += "Option $word was skipped."
                    i + 1
                }

                else -> {
                    positional(word)
                    i + 1
                }
            }
        }

        private fun arg(
            words: List<String>,
            i: Int,
            n: Int,
        ): String = words.getOrNull(i + n) ?: throw IllegalArgumentException("Option ${words[i]} is missing a value.")

        private fun positional(word: String) {
            when {
                ':' in word -> data = word
                '/' in word -> component = ComponentName.unflatten(word)
                else -> packageName = word
            }
        }

        private fun typed(
            key: String,
            type: ExtraType,
            text: String,
        ): Extra =
            when (val parsed = type.parse(text)) {
                is ExtraParseResult.Valid -> Extra(key, parsed.value)
                is ExtraParseResult.Invalid -> throw IllegalArgumentException("Extra \"$key\": ${parsed.problem}")
            }
    }
}

/** A parsed `am` command: the intent, how it is sent, and what was skipped. */
public data class AmParse(
    val spec: IntentSpec,
    val mode: LaunchMode,
    val warnings: List<String>,
)
