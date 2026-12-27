package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/** One text for each calculation, because the format of a sealed type cannot hold an enum. */
internal object CalculationSerializer : KSerializer<Calculation> {
    private const val PERCENTILE = "PERCENTILE_"

    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("Calculation", PrimitiveKind.STRING)

    override fun serialize(
        encoder: Encoder,
        value: Calculation,
    ) {
        encoder.encodeString(
            when (value) {
                is Calculation.Standard -> value.name
                is Calculation.Percentile -> PERCENTILE + value.percent
            },
        )
    }

    override fun deserialize(decoder: Decoder): Calculation {
        val name = decoder.decodeString()
        return name.removePrefix(PERCENTILE).toIntOrNull()?.let(Calculation::Percentile)
            ?: Calculation.Standard.entries.find { it.name == name }
            ?: throw SerializationException("$name is not a calculation")
    }
}
