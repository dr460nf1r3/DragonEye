package org.dr460nf1r3.dragoneye.core.auth.http

import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

private val JSON = Json { ignoreUnknownKeys = true }

/** Null if the text is not the expected JSON. The exception is dropped because its message quotes the text. */
internal fun <T> String.parseJsonOrNull(format: DeserializationStrategy<T>): T? =
    try {
        JSON.decodeFromString(format, this)
    } catch (_: SerializationException) {
        null
    }
