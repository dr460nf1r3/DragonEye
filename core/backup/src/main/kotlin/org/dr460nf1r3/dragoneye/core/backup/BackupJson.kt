package org.dr460nf1r3.dragoneye.core.backup

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import org.dr460nf1r3.dragoneye.core.model.isNestedTooDeep
import java.time.DateTimeException

/**
 * The debug information would quote the file in an exception. A default can change later, so the file has each value.
 */
@OptIn(ExperimentalSerializationApi::class)
internal val CONTENT_JSON =
    Json {
        ignoreUnknownKeys = true
        exceptionsWithDebugInfo = false
        encodeDefaults = true
    }

/** Leaves the key out without a password, and the content with one. */
internal val FILE_JSON =
    Json(CONTENT_JSON) {
        explicitNulls = false
    }

/** Null if the [text] is not what the [format] expects. */
internal fun <T> Json.read(
    format: KSerializer<T>,
    text: String,
): T? = if (isNestedTooDeep(text)) null else orNull { decodeFromString(format, text) }

/** Reads the text of the [element], because the library ends with an `IndexOutOfBoundsException` for some elements. */
internal fun <T> Json.read(
    format: KSerializer<T>,
    element: JsonElement,
): T? = read(format, element.toString())

// The first exception is also the one of the library. A serializer of a time throws the second one.
private inline fun <T> orNull(decode: () -> T): T? =
    try {
        decode()
    } catch (_: IllegalArgumentException) {
        null
    } catch (_: DateTimeException) {
        null
    }
