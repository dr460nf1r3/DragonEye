package org.dr460nf1r3.dragoneye.core.auth

import androidx.datastore.core.DataStore
import androidx.datastore.core.Serializer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.io.IOException

/** A device without free storage or with a busy Android Keystore. */
internal object BrokenStorage : SealedStorage {
    override fun <T> open(
        name: String,
        serializer: Serializer<T>,
    ): DataStore<T> =
        object : DataStore<T> {
            override val data: Flow<T> = flow { throw IOException("No access") }

            override suspend fun updateData(transform: suspend (t: T) -> T): T = throw IOException("No space")
        }
}
