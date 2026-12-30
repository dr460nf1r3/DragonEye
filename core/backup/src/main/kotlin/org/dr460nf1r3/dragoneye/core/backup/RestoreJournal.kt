package org.dr460nf1r3.dragoneye.core.backup

import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.then

internal class RestoreJournal(
    private val file: JournalFile,
    private val logger: Logger,
) {
    /** Null if each restore is complete. */
    suspend fun read(): Outcome<RestoreRecord?> =
        file.read().then { text ->
            val record = text?.let { CONTENT_JSON.read(RestoreRecord.serializer(), it) }
            if (text != null && record == null) logger.warn("The journal of a restore cannot be read")
            Outcome.Success(record)
        }

    suspend fun write(record: RestoreRecord): Outcome<Unit> =
        file.write(CONTENT_JSON.encodeToString(RestoreRecord.serializer(), record))

    suspend fun delete(): Outcome<Unit> = file.delete()
}
