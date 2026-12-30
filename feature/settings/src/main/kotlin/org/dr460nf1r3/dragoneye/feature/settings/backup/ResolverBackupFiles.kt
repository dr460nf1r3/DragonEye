package org.dr460nf1r3.dragoneye.feature.settings.backup

import android.content.ContentResolver
import android.provider.DocumentsContract
import androidx.core.net.toUri
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.dr460nf1r3.dragoneye.core.backup.LARGEST_FILE
import java.io.IOException

private const val REPLACE_ALL = "wt"

internal class ResolverBackupFiles(
    private val resolver: ContentResolver,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : BackupFiles {
    override suspend fun read(address: String): FileContent =
        ask {
            resolver.openInputStream(address.toUri())?.use { stream ->
                val bytes = stream.readNBytes(LARGEST_FILE + 1)
                if (bytes.size > LARGEST_FILE) FileContent.TooLarge else FileContent.Bytes(bytes)
            }
        } ?: FileContent.NotReadable

    // Without the mode for it, the rest of a larger file stays behind the new content.
    override suspend fun write(
        address: String,
        content: ByteArray,
    ): Boolean = ask { resolver.openOutputStream(address.toUri(), REPLACE_ALL)?.use { it.write(content) } } != null

    override suspend fun delete(address: String): Boolean =
        ask { DocumentsContract.deleteDocument(resolver, address.toUri()) } == true

    // Each app can offer files to the picker, and these are the errors that Android passes on from it.
    private suspend fun <T> ask(call: () -> T?): T? =
        withContext(dispatcher) {
            try {
                call()
            } catch (_: IOException) {
                null
            } catch (_: SecurityException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            } catch (_: IllegalStateException) {
                null
            } catch (_: UnsupportedOperationException) {
                null
            }
        }
}
