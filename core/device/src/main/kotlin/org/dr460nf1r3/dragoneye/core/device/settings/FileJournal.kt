package org.dr460nf1r3.dragoneye.core.device.settings

import android.util.AtomicFile
import com.google.crypto.tink.Aead
import org.dr460nf1r3.dragoneye.core.backup.JournalFile
import org.dr460nf1r3.dragoneye.core.device.sealed.replaceContent
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import java.io.File
import java.io.FileNotFoundException
import java.security.GeneralSecurityException

/**
 * The [file] is only there while a restore of a backup is not complete. It has the old settings, and the key of a model
 * is one of them, so [key] encrypts it.
 */
internal class FileJournal(
    private val file: File,
    private val key: Aead,
    private val logger: Logger,
) : JournalFile {
    private val content = AtomicFile(file)

    override suspend fun read(): Outcome<String?> =
        outcomeOf(logger, CONTENT) {
            try {
                textOf(content.readFully())
            } catch (_: FileNotFoundException) {
                null
            }
        }

    override suspend fun write(text: String): Outcome<Unit> =
        outcomeOf(logger, CONTENT) {
            content.replaceContent(key.encrypt(text.encodeToByteArray(), PURPOSE))
        }

    // An older version of the app wrote the text without encryption, and an update can come between two starts.
    private fun textOf(bytes: ByteArray): String? =
        try {
            key.decrypt(bytes, PURPOSE).decodeToString()
        } catch (exception: GeneralSecurityException) {
            val plain = bytes.decodeToString().takeIf { it.startsWith('{') }
            if (plain == null) logger.warn("The $CONTENT cannot be decrypted", exception)
            plain
        }

    override suspend fun delete(): Outcome<Unit> {
        content.delete()
        return if (file.exists()) Outcome.Failure(StackError.StorageFailed) else Outcome.Success(Unit)
    }

    private companion object {
        const val CONTENT = "steps of a restore"
        val PURPOSE = "restore-journal".toByteArray()
    }
}
