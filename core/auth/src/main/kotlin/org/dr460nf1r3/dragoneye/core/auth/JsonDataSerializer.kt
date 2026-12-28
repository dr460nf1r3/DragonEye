package org.dr460nf1r3.dragoneye.core.auth

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.io.OutputStream

/** Keeps a value of a DataStore as JSON. An unknown key is not an error, so an older version of the app can read it. */
public class JsonDataSerializer<T>(
    private val format: KSerializer<T>,
    override val defaultValue: T,
) : Serializer<T> {
    override suspend fun readFrom(input: InputStream): T =
        try {
            JSON.decodeFromString(format, input.readBytes().decodeToString())
        } catch (exception: SerializationException) {
            throw CorruptionException("The file does not have the expected JSON", exception)
        }

    override suspend fun writeTo(
        t: T,
        output: OutputStream,
    ) {
        output.write(JSON.encodeToString(format, t).encodeToByteArray())
    }

    private companion object {
        /** The file can have a token, and the debug information quotes the file in the exception. */
        @OptIn(ExperimentalSerializationApi::class)
        val JSON =
            Json {
                ignoreUnknownKeys = true
                exceptionsWithDebugInfo = false
            }
    }
}
