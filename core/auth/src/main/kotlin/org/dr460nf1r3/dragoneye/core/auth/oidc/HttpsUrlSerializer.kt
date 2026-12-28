package org.dr460nf1r3.dragoneye.core.auth.oidc

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/** The browser opens one of the addresses, so the HTTP client of the app is not the only place that needs HTTPS. */
internal object HttpsUrlSerializer : KSerializer<HttpUrl> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("org.dr460nf1r3.dragoneye.HttpsUrl", PrimitiveKind.STRING)

    override fun serialize(
        encoder: Encoder,
        value: HttpUrl,
    ) {
        encoder.encodeString(value.toString())
    }

    override fun deserialize(decoder: Decoder): HttpUrl =
        decoder.decodeString().toHttpUrlOrNull()?.takeIf { it.isHttps }
            ?: throw SerializationException("Expected an HTTPS URL")
}
