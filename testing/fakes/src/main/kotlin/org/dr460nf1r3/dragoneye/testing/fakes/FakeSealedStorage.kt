package org.dr460nf1r3.dragoneye.testing.fakes

import androidx.datastore.core.DataStore
import androidx.datastore.core.Serializer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.dr460nf1r3.dragoneye.core.auth.SealedStorage
import java.io.ByteArrayOutputStream

/** Keeps the bytes that the serializer writes in memory, so a test also runs the serializer. */
class FakeSealedStorage : SealedStorage {
    private val files = mutableMapOf<String, MemoryFile>()

    override fun <T> open(
        name: String,
        serializer: Serializer<T>,
    ): DataStore<T> = MemoryDataStore(files.getOrPut(name, ::MemoryFile), serializer)

    private class MemoryFile {
        val content = MutableStateFlow<ByteArray?>(null)
        val writes = Mutex()
    }

    private class MemoryDataStore<T>(
        private val file: MemoryFile,
        private val serializer: Serializer<T>,
    ) : DataStore<T> {
        override val data: Flow<T> = file.content.map(::read)

        override suspend fun updateData(transform: suspend (t: T) -> T): T =
            file.writes.withLock {
                val updated = transform(read(file.content.value))
                val output = ByteArrayOutputStream()
                serializer.writeTo(updated, output)
                file.content.value = output.toByteArray()
                updated
            }

        private suspend fun read(content: ByteArray?): T =
            content?.let { serializer.readFrom(it.inputStream()) } ?: serializer.defaultValue
    }
}
