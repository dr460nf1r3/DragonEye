package org.dr460nf1r3.dragoneye.core.device.sealed

import android.util.AtomicFile
import com.google.crypto.tink.Aead
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.dr460nf1r3.dragoneye.core.dashboard.SnapshotFormat
import org.dr460nf1r3.dragoneye.core.dashboard.SnapshotStore
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.SnapshotSummary
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import java.io.File
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.MessageDigest

/**
 * One encrypted file for each dashboard. A server gives the UID, so the name of the file is only its digest.
 * The digests are part of the encryption, so a file is not valid in the place of another one.
 */
internal class EncryptedSnapshotStore(
    private val directory: File,
    private val key: Aead,
    private val logger: Logger,
    private val disk: CoroutineDispatcher = Dispatchers.IO,
) : SnapshotStore {
    private val files = Mutex()

    /** The name of a file does not tell its dashboard, so this reads each snapshot. */
    override suspend fun list(profile: ProfileId): List<SnapshotSummary> {
        val saved = withFiles("listed", fallback = emptyList()) { directoryOf(profile).listFiles().orEmpty().toList() }
        return saved.mapNotNull { file -> withFiles("read", fallback = null) { contentOf(file) } }.map { snapshot ->
            SnapshotSummary(
                uid = snapshot.resolved.dashboard.uid,
                title = snapshot.resolved.dashboard.title,
                takenAt = snapshot.takenAt,
            )
        }
    }

    override suspend fun read(
        profile: ProfileId,
        uid: String,
    ): DashboardSnapshot? =
        withFiles("read", fallback = null) {
            fileOf(profile, uid).takeIf { it.exists() }?.let(::contentOf)
        }

    override suspend fun write(
        profile: ProfileId,
        snapshot: DashboardSnapshot,
    ) {
        val uid = snapshot.resolved.dashboard.uid
        withFiles("saved", fallback = Unit) {
            val content = SnapshotFormat.encode(snapshot).encodeToByteArray()
            val file = fileOf(profile, uid)
            file.parentFile?.mkdirs()
            AtomicFile(file).replaceContent(key.encrypt(content, contextOf(file)))
        }
    }

    override suspend fun delete(
        profile: ProfileId,
        uid: String,
    ) {
        withFiles("deleted", fallback = Unit) { AtomicFile(fileOf(profile, uid)).delete() }
    }

    override suspend fun deleteAll(profile: ProfileId) {
        withFiles("deleted", fallback = Unit) {
            val isDeleted = directoryOf(profile).deleteRecursively()
            if (!isDeleted) logger.warn("Some snapshots of a profile were not deleted")
        }
    }

    private suspend fun <T> withFiles(
        action: String,
        fallback: T,
        work: () -> T,
    ): T =
        withContext(disk) {
            files.withLock {
                try {
                    work()
                } catch (exception: IOException) {
                    fallback.also { logger.warn("A snapshot was not $action", exception) }
                } catch (exception: GeneralSecurityException) {
                    fallback.also { logger.warn("A snapshot was not $action", exception) }
                } catch (_: IllegalArgumentException) {
                    fallback.also { logger.warn("Another version of the app wrote a snapshot") }
                }
            }
        }

    private fun directoryOf(profile: ProfileId) = File(directory, digest(profile.value))

    private fun fileOf(
        profile: ProfileId,
        uid: String,
    ) = File(directoryOf(profile), digest(uid))

    private fun contentOf(file: File): DashboardSnapshot {
        val content = key.decrypt(AtomicFile(file).readFully(), contextOf(file))
        return SnapshotFormat.decode(content.decodeToString())
    }

    private fun contextOf(file: File): ByteArray = "${file.parentFile?.name.orEmpty()}/${file.name}".toByteArray()

    private fun digest(text: String): String =
        MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).toHexString()
}
