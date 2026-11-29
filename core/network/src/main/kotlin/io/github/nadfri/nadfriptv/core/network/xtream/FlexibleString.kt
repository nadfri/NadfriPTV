package io.github.nadfri.nadfriptv.core.network.xtream

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive

/**
 * Xtream panels are inconsistent: the same field comes as `12`, `"12"`, `""`, `null` or even `[]`.
 * This reads any of them as a trimmed string, or null when there is no usable value.
 */
internal object FlexibleStringSerializer : KSerializer<String?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("FlexibleString", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): String? {
        val element = (decoder as JsonDecoder).decodeJsonElement()
        if (element !is JsonPrimitive || element is JsonNull) return null
        return element.content.trim().takeUnless { it.isEmpty() || it.equals("null", ignoreCase = true) }
    }

    override fun serialize(encoder: Encoder, value: String?) = encoder.encodeString(value.orEmpty())
}

internal typealias Flex =
    @Serializable(with = FlexibleStringSerializer::class)
    String?
