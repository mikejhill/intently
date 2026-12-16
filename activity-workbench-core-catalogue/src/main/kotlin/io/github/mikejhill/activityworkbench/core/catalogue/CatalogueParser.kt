package io.github.mikejhill.activityworkbench.core.catalogue

import io.github.mikejhill.activityworkbench.core.intent.ComponentName
import io.github.mikejhill.activityworkbench.core.intent.ExtraParseResult
import io.github.mikejhill.activityworkbench.core.intent.ExtraType
import io.github.mikejhill.activityworkbench.core.intent.LaunchMode
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Reads catalogue files (see `catalogue/README.md` and `catalogue/schema/catalogue.schema.json`)
 * and checks the rules the JSON schema cannot express.
 */
public object CatalogueParser {
    /** The newest file format this parser reads. */
    public const val SCHEMA_VERSION: Int = 1

    private val json = Json { ignoreUnknownKeys = false }
    private val idPattern = Regex("[A-Za-z0-9_.$-]+")
    private val oemPattern = Regex("[a-z0-9-]+")

    /**
     * Parses one file. [source] names it in errors and in [CatalogueEntry.source].
     *
     * @throws CatalogueException when the file is malformed or breaks a rule.
     */
    public fun parse(
        text: String,
        source: String,
    ): List<CatalogueEntry> {
        val file = decodeFile(text, source)
        if (file.schemaVersion > SCHEMA_VERSION) {
            throw CatalogueException("$source: schemaVersion ${file.schemaVersion} is newer than $SCHEMA_VERSION.")
        }
        val entries = file.entries.map { toEntry(it, source) }
        requireUniqueIds(entries)
        return entries
    }

    /**
     * Parses several files, keyed by source name, and checks ids are unique across all of them.
     *
     * @throws CatalogueException when any file is invalid.
     */
    public fun parseAll(files: Map<String, String>): List<CatalogueEntry> {
        val entries = files.flatMap { (source, text) -> parse(text, source) }
        requireUniqueIds(entries)
        return entries
    }

    private fun decodeFile(
        text: String,
        source: String,
    ): CatalogueFileDto =
        try {
            json.decodeFromString(CatalogueFileDto.serializer(), text)
        } catch (e: IllegalArgumentException) {
            // SerializationException is an IllegalArgumentException.
            throw CatalogueException("$source: ${e.message}", e)
        }

    private fun requireUniqueIds(entries: List<CatalogueEntry>) {
        entries.groupBy { it.id }.values.firstOrNull { it.size > 1 }?.let { dupes ->
            throw CatalogueException("Entry id \"${dupes[0].id}\" appears in ${dupes.joinToString { it.source }}.")
        }
    }

    private fun toEntry(
        dto: CatalogueEntryDto,
        source: String,
    ): CatalogueEntry {
        fun fail(message: String): Nothing = throw CatalogueException("$source, entry \"${dto.id}\": $message")
        if (!idPattern.matches(dto.id)) fail("id may contain only letters, digits, '.', '_', '$' and '-'.")
        if (dto.label.isBlank()) fail("label is blank.")
        if (dto.action.isNullOrBlank() && dto.component.isNullOrBlank()) fail("set an action or a component.")
        val component =
            dto.component?.let { ComponentName.unflatten(it) ?: fail("component \"$it\" is not pkg/Class.") }
        if (!oemPattern.matches(dto.oem)) fail("oem must be lowercase letters, digits and '-'.")
        if (dto.minSdk != null && dto.maxSdk != null && dto.minSdk > dto.maxSdk) fail("minSdk is above maxSdk.")
        val mode =
            LaunchMode.entries.firstOrNull { it.name.equals(dto.mode, ignoreCase = true) }
                ?: fail(
                    "mode \"${dto.mode}\" is not one of ${LaunchMode.entries.joinToString { it.name.lowercase() }}.",
                )
        val extras = dto.extras.map { extra -> toExtra(extra, ::fail) }
        extras
            .groupBy { it.key }
            .keys
            .takeIf { it.size != extras.size }
            ?.let { fail("an extra key repeats.") }
        return CatalogueEntry(
            id = dto.id,
            label = dto.label,
            description = dto.description,
            action = dto.action,
            component = component,
            data = dto.data,
            type = dto.type,
            categories = dto.categories,
            extras = extras,
            mode = mode,
            oem = dto.oem,
            minSdk = dto.minSdk,
            maxSdk = dto.maxSdk,
            verified = dto.verified,
            tags = dto.tags,
            source = source,
        )
    }

    private fun toExtra(
        dto: CatalogueExtraDto,
        fail: (String) -> Nothing,
    ): CatalogueExtra {
        if (dto.key.isBlank()) fail("an extra has a blank key.")
        val type = ExtraType.fromId(dto.type) ?: fail("extra \"${dto.key}\" has unknown type \"${dto.type}\".")
        dto.example?.let { example ->
            val parsed = type.parse(example)
            if (parsed is ExtraParseResult.Invalid) fail("extra \"${dto.key}\" example: ${parsed.problem}")
        }
        return CatalogueExtra(dto.key, type, dto.description, dto.required, dto.example)
    }

    @Serializable
    private data class CatalogueFileDto(
        @SerialName("\$schema") val schema: String? = null,
        val schemaVersion: Int,
        val entries: List<CatalogueEntryDto>,
    )

    @Serializable
    private data class CatalogueEntryDto(
        val id: String,
        val label: String,
        val description: String? = null,
        val action: String? = null,
        val component: String? = null,
        val data: String? = null,
        val type: String? = null,
        val categories: List<String> = emptyList(),
        val extras: List<CatalogueExtraDto> = emptyList(),
        val mode: String = "start_activity",
        val oem: String = CatalogueEntry.AOSP,
        val minSdk: Int? = null,
        val maxSdk: Int? = null,
        val verified: Boolean = false,
        val tags: List<String> = emptyList(),
    )

    @Serializable
    private data class CatalogueExtraDto(
        val key: String,
        val type: String,
        val description: String? = null,
        val required: Boolean = false,
        val example: String? = null,
    )
}

/** A catalogue file is malformed or breaks a catalogue rule. */
public class CatalogueException(
    message: String,
    cause: Throwable? = null,
) : IllegalArgumentException(message, cause)
