package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import java.util.Base64

private const val BYTES = 8
private const val DIGITS = 16

// Base64 writes three bytes as four letters.
private const val GROUP_BYTES = 3
private const val GROUP_LETTERS = 4

/** One text in Base64 with the eight bytes of each fingerprint, which needs half the space of a list. */
internal object PackedFingerprints : KSerializer<List<Fingerprint>> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("org.dr460nf1r3.dragoneye.PackedFingerprints", PrimitiveKind.STRING)

    override fun serialize(
        encoder: Encoder,
        value: List<Fingerprint>,
    ) {
        val bytes = value.joinToString("") { it.value }.hexToByteArray()
        encoder.encodeString(Base64.getEncoder().encodeToString(bytes))
    }

    override fun deserialize(decoder: Decoder): List<Fingerprint> =
        Base64
            .getDecoder()
            .decode(decoder.decodeString())
            .toHexString()
            .chunked(DIGITS)
            .map(::Fingerprint)

    /** How many fingerprints fit into this [space] of bytes. */
    fun countIn(space: Int): Int = space.coerceAtLeast(0) / GROUP_LETTERS * GROUP_BYTES / BYTES
}
