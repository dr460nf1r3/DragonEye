package org.dr460nf1r3.dragoneye.core.device.sealed

import android.util.AtomicFile
import com.google.crypto.tink.Aead
import org.dr460nf1r3.dragoneye.core.kept.KeptHeader
import org.dr460nf1r3.dragoneye.core.kept.KeptKind
import org.dr460nf1r3.dragoneye.core.model.Logger
import java.io.File
import java.security.GeneralSecurityException
import java.time.Instant

/**
 * Reads and writes single entries. An entry that nothing can read any more is deleted. A Keystore that does not answer
 * is an `IOException`, and the entry then stays for a later attempt.
 */
internal class KeptFiles(
    private val folders: OwnedFolders,
    private val key: Aead,
    private val logger: Logger,
) {
    fun header(file: File): KeptHeader? = unlessInvalid(file) { entry(file).header() }

    /** The newest entry is the first one. A read can delete the rest of a write that is in the list of the files. */
    fun headersIn(folder: File): Map<File, KeptHeader> =
        folder
            .listFiles()
            .orEmpty()
            .asSequence()
            .mapNotNull { file -> file.takeIf(File::exists)?.let(::header)?.let { file to it } }
            .sortedByDescending { (_, header) -> header.readAt }
            .toMap()

    /** The header and the content, or null if the entry is missing or of another version. */
    fun <T> read(
        file: File,
        kind: KeptKind<T>,
    ): Pair<KeptHeader, T>? =
        if (file.exists()) {
            unlessInvalid(file) {
                val found = entry(file).read { it.version == kind.version }
                val (header, content) = requireNotNull(found) { "Another version" }
                header to kind.decode(content)
            }
        } else {
            null
        }

    fun write(
        file: File,
        header: KeptHeader,
        content: String,
    ) {
        file.parentFile?.mkdirs()
        entry(file).write(header, content)
    }

    fun delete(file: File) = AtomicFile(file).delete()

    fun deleteBefore(oldest: Instant) {
        folders.allFiles().filter { file -> header(file)?.run { readAt < oldest } == true }.forEach(::delete)
    }

    /** Deletes the oldest entries that can be evicted until all files together have at most this [size]. */
    fun shrinkTo(size: Long) {
        val files = folders.allFiles()
        var excess = files.sumOf { it.length() } - size
        if (excess <= 0) return
        val evictable = files.associateWith(::header).filterValues { it?.isEvictable == true }
        evictable.entries.sortedBy { it.value?.readAt }.forEach { (file, _) ->
            if (excess > 0) {
                excess -= file.length()
                delete(file)
            }
        }
    }

    private fun <T> unlessInvalid(
        file: File,
        read: () -> T,
    ): T? =
        try {
            read()
        } catch (exception: GeneralSecurityException) {
            logger.warn("A kept entry cannot be decrypted and is deleted", exception)
            delete(file)
            null
        } catch (_: IllegalArgumentException) {
            logger.warn("Another version of the app wrote a kept entry, which is deleted")
            delete(file)
            null
        }

    private fun entry(file: File) = SealedEntry(file, folders.placeOf(file), key)
}
