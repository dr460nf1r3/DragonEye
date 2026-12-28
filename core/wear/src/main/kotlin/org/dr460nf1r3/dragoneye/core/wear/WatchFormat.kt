package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.DateTimeException

/**
 * The bytes between the phone and the watch, whose apps have an update of their own.
 *
 * A new field with a default needs no new [VERSION], because the reader ignores what it does not know. Everything else
 * does, also a new constant of an enum.
 */
internal object WatchFormat {
    const val VERSION = 2

    private val json = Json { ignoreUnknownKeys = true }

    fun <T> encode(
        serializer: KSerializer<T>,
        value: T,
    ): ByteArray = json.encodeToString(Envelope.serializer(serializer), Envelope(VERSION, value)).encodeToByteArray()

    fun <T> decode(
        serializer: KSerializer<T>,
        bytes: ByteArray,
    ): Decoded<T> =
        try {
            val text = bytes.decodeToString()
            val version = json.decodeFromString(Header.serializer(), text).version
            when {
                version > VERSION -> Decoded.FromNewerApp
                version < VERSION -> Decoded.FromOlderApp
                else -> Decoded.Content(json.decodeFromString(Envelope.serializer(serializer), text).content)
            }
        } catch (_: IllegalArgumentException) {
            Decoded.Broken
        } catch (_: DateTimeException) {
            Decoded.Broken
        }

    @Serializable
    private data class Header(
        val version: Int,
    )

    @Serializable
    private data class Envelope<T>(
        val version: Int,
        val content: T,
    )
}
