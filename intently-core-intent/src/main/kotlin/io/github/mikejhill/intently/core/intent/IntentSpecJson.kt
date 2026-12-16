package io.github.mikejhill.activityworkbench.core.intent

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** The JSON form saved launches are stored and shared in. Unknown keys are ignored so newer files still load. */
public object IntentSpecJson {
    private val json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = false
            classDiscriminator = "kind"
        }

    /** Encodes [spec] as compact JSON. */
    public fun encode(spec: IntentSpec): String = json.encodeToString(IntentSpec.serializer(), spec)

    /**
     * Decodes JSON written by [encode].
     *
     * @throws IllegalArgumentException when [text] is not a valid intent document.
     */
    public fun decode(text: String): IntentSpec =
        try {
            json.decodeFromString(IntentSpec.serializer(), text)
        } catch (e: SerializationException) {
            throw IllegalArgumentException("Not a valid intent document: ${e.message}", e)
        }
}
