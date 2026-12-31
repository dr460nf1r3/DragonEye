package org.dr460nf1r3.dragoneye.core.device.settings

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.serialization.KSerializer
import org.dr460nf1r3.dragoneye.core.auth.JsonDataSerializer
import org.dr460nf1r3.dragoneye.core.model.Logger
import java.io.File

/** Opens the JSON files of one [directory]. */
internal class JsonFiles(
    private val directory: File,
    private val scope: CoroutineScope,
    private val logger: Logger,
) {
    /** The value is [unreadable] if the file is damaged. */
    fun <T> open(
        name: String,
        format: KSerializer<T>,
        initial: T,
        unreadable: T,
    ): DataStore<T> =
        DataStoreFactory.create(
            serializer = JsonDataSerializer(format, initial),
            corruptionHandler =
                ReplaceFileCorruptionHandler { exception ->
                    logger.warn("The settings file $name cannot be read", exception)
                    unreadable
                },
            scope = scope,
            produceFile = { File(directory, name) },
        )
}
