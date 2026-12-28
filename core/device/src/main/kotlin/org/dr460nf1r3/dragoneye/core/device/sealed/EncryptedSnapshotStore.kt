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
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import java.io.File
import java.io.IOException
import java.security.GeneralSecurityException

/** One encrypted file for each dashboard of a user, in the [folders] that decide who owns it. */
internal class EncryptedSnapshotStore(
    private val folders: SnapshotFolders,
    private val key: Aead,
    private val logger: Logger,
    private val disk: CoroutineDispatcher = Dispatchers.IO,
) : SnapshotStore,
    ProfileData {
    private val files = Mutex()

    /** The name of a file does not tell its dashboard, so this reads each snapshot. */
    override suspend fun list(profile: ProfileId): List<SnapshotSummary> {
        val saved =
            withFiles("listed", fallback = emptyList()) {
                folders
                    .ofUser(profile)
                    ?.listFiles()
                    .orEmpty()
                    .toList()
            }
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
            folders
                .ofUser(profile)
                ?.let { folders.fileOf(it, uid) }
                ?.takeIf { it.exists() }
                ?.let(::contentOf)
        }

    override suspend fun write(
        profile: ProfileId,
        snapshot: DashboardSnapshot,
    ) {
        withFiles("saved", fallback = Unit) {
            folders.ofUser(profile)?.let { directory ->
                val content = SnapshotFormat.encode(snapshot).encodeToByteArray()
                val file = folders.fileOf(directory, snapshot.resolved.dashboard.uid)
                directory.mkdirs()
                AtomicFile(file).replaceContent(key.encrypt(content, folders.contextOf(file)))
            }
        }
    }

    override suspend fun delete(
        profile: ProfileId,
        uid: String,
    ) {
        withFiles("deleted", fallback = Unit) {
            folders.ofUser(profile)?.let { AtomicFile(folders.fileOf(it, uid)).delete() }
        }
    }

    override suspend fun deleteAll(profile: ProfileId) {
        withFiles("deleted", fallback = Unit) { folders.deleteAll(profile) }
    }

    override suspend fun forget(
        profile: ProfileId,
        end: ProfileEnd,
    ) {
        if (end != ProfileEnd.SESSION_ENDED) deleteAll(profile)
    }

    private suspend fun <T> withFiles(
        action: String,
        fallback: T,
        work: suspend () -> T,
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

    private fun contentOf(file: File): DashboardSnapshot {
        val content = key.decrypt(AtomicFile(file).readFully(), folders.contextOf(file))
        return SnapshotFormat.decode(content.decodeToString())
    }
}
