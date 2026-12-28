package org.dr460nf1r3.dragoneye.core.device.sealed

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.tink.AeadSerializer
import com.google.crypto.tink.Aead
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.dr460nf1r3.dragoneye.core.auth.SealedStorage
import org.dr460nf1r3.dragoneye.core.model.Logger
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.concurrent.ConcurrentHashMap

/**
 * One file for each name. The name is part of the encryption, so the content is not valid in another file. The
 * [plainFiles] are what an older version of the app wrote without encryption, by the name that they have here.
 */
internal class EncryptedStorage(
    private val directory: File,
    private val key: Aead,
    private val scope: CoroutineScope,
    private val logger: Logger,
    plainFiles: Map<String, File> = emptyMap(),
) : SealedStorage {
    private val plainFiles = plainFiles.mapValues { (_, file) -> PlainFile(file) }
    private val files = ConcurrentHashMap<String, DataStore<ByteArray>>()

    override fun <T> open(
        name: String,
        serializer: Serializer<T>,
    ): DataStore<T> = DecodedStore(files.computeIfAbsent(name, ::openFile), serializer)

    /** An access makes the file, and the first start of the app does not need the Keystore for an empty one. */
    fun has(name: String): Boolean = File(directory, name).exists()

    /** Without it, a plain file stays until something reads its content. */
    suspend fun movePlainFiles() {
        plainFiles.filterValues { it.isThere() }.keys.forEach { name ->
            try {
                files.computeIfAbsent(name, ::openFile).data.first()
            } catch (exception: IOException) {
                logger.warn("The file $name is not encrypted yet", exception)
            }
        }
    }

    private fun openFile(name: String): DataStore<ByteArray> =
        DataStoreFactory.create(
            serializer = AeadSerializer(key, Bytes, name.toByteArray()),
            corruptionHandler =
                ReplaceFileCorruptionHandler {
                    logger.warn("The encrypted file $name cannot be read and starts empty")
                    Bytes.defaultValue
                },
            migrations = listOfNotNull(plainFiles[name]),
            scope = scope,
            produceFile = { File(directory, name) },
        )

    private inner class DecodedStore<T>(
        private val file: DataStore<ByteArray>,
        private val serializer: Serializer<T>,
    ) : DataStore<T> {
        override val data: Flow<T> = file.data.map(::decode)

        override suspend fun updateData(transform: suspend (t: T) -> T): T =
            decode(
                file.updateData { content ->
                    val before = decode(content)
                    val after = transform(before)
                    if (after == before) content else encode(after)
                },
            )

        private suspend fun encode(value: T): ByteArray =
            ByteArrayOutputStream().also { serializer.writeTo(value, it) }.toByteArray()

        private suspend fun decode(content: ByteArray): T =
            try {
                if (content.isEmpty()) serializer.defaultValue else serializer.readFrom(content.inputStream())
            } catch (exception: CorruptionException) {
                logger.warn("Another version of the app wrote an encrypted file", exception)
                serializer.defaultValue
            }
    }

    private object Bytes : Serializer<ByteArray> {
        override val defaultValue = ByteArray(0)

        override suspend fun readFrom(input: InputStream): ByteArray = input.readBytes()

        override suspend fun writeTo(
            t: ByteArray,
            output: OutputStream,
        ) {
            output.write(t)
        }
    }
}
