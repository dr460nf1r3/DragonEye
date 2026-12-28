package org.dr460nf1r3.dragoneye.core.device.sealed

import androidx.datastore.core.DataMigration
import java.io.File
import java.nio.file.Files

/**
 * Moves the [file] of an older version into its encrypted file. DataStore deletes it only after the write, and tries
 * again if one of them fails. The encrypted content is newer if the app ended between them.
 */
internal class PlainFile(
    private val file: File,
) : DataMigration<ByteArray> {
    private val leftoverOfWrite = File("${file.path}.tmp")

    /** Also true for the leftover of a write, which can have the same content. */
    fun isThere(): Boolean = file.exists() || leftoverOfWrite.exists()

    override suspend fun shouldMigrate(currentData: ByteArray): Boolean = isThere()

    override suspend fun migrate(currentData: ByteArray): ByteArray =
        if (currentData.isEmpty() && file.exists()) file.readBytes() else currentData

    override suspend fun cleanUp() {
        listOf(file, leftoverOfWrite).forEach { Files.deleteIfExists(it.toPath()) }
    }
}
