package org.dr460nf1r3.dragoneye.data.prometheus

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import java.time.Instant
import java.time.OffsetDateTime

/** Prometheus writes this time if there was no such event yet. */
internal val NEVER: Instant = Instant.parse("0001-01-01T00:00:00Z")

internal fun Instant.unlessNever(): Instant? = takeIf { it != NEVER }

/** Prometheus writes a time in the zone of its server. */
internal object PrometheusTime : KSerializer<Instant> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("org.dr460nf1r3.dragoneye.PrometheusTime", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): Instant = OffsetDateTime.parse(decoder.decodeString()).toInstant()

    override fun serialize(
        encoder: Encoder,
        value: Instant,
    ) {
        encoder.encodeString(value.toString())
    }
}
