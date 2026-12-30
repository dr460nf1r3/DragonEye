package org.dr460nf1r3.dragoneye.core.device.settings

import android.util.AtomicFile
import org.dr460nf1r3.dragoneye.core.backup.JournalFile
import org.dr460nf1r3.dragoneye.core.device.sealed.replaceContent
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import java.io.File
import java.io.FileNotFoundException

/** The [file] is only there while a restore of a backup is not complete. */
internal class FileJournal(
    private val file: File,
    private val logger: Logger,
) : JournalFile {
    private val content = AtomicFile(file)

    override suspend fun read(): Outcome<String?> =
        outcomeOf(logger, CONTENT) {
            try {
                content.readFully().decodeToString()
            } catch (_: FileNotFoundException) {
                null
            }
        }

    override suspend fun write(text: String): Outcome<Unit> =
        outcomeOf(logger, CONTENT) { content.replaceContent(text.encodeToByteArray()) }

    override suspend fun delete(): Outcome<Unit> {
        content.delete()
        return if (file.exists()) Outcome.Failure(StackError.StorageFailed) else Outcome.Success(Unit)
    }

    private companion object {
        const val CONTENT = "steps of a restore"
    }
}
