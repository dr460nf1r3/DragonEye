package org.dr460nf1r3.dragoneye.core.device.sealed

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.dr460nf1r3.dragoneye.core.kept.Dated
import org.dr460nf1r3.dragoneye.core.kept.KeptEntry
import org.dr460nf1r3.dragoneye.core.kept.KeptHeader
import org.dr460nf1r3.dragoneye.core.kept.KeptKind
import org.dr460nf1r3.dragoneye.core.kept.KeptStore
import org.dr460nf1r3.dragoneye.core.kept.toHeader
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import java.io.File
import java.io.IOException
import java.time.Clock

/** One encrypted file for each entry, in the [folders] that decide who owns it. */
internal class EncryptedKeptStore(
    private val folders: KeptFolders,
    private val files: KeptFiles,
    private val clock: Clock,
    private val logger: Logger,
    private val limits: KeptLimits = KeptLimits(),
    private val disk: CoroutineDispatcher = Dispatchers.IO,
) : KeptStore,
    ProfileData {
    private val lock = Mutex()
    private var isAgeChecked = false

    override suspend fun ownerOf(profile: Profile): String? = folders.ownerOf(profile)

    override suspend fun <T> read(
        profile: Profile,
        kind: KeptKind<T>,
        id: String,
    ): Dated<T>? =
        withFiles(fallback = null) {
            val found = fileOf(profile, kind, id)?.let { files.read(it, kind) }
            found?.let { (header, value) -> Dated(value, header.readAt) }
        }

    override suspend fun <T> write(
        profile: Profile,
        entry: KeptEntry<T>,
    ) {
        val content = withContext(disk) { entry.kind.encode(entry.value.value) }
        val size = content.encodeToByteArray().size
        if (size > limits.entry) {
            logger.warn("An entry of the kind ${entry.kind.name} is too large to keep: $size bytes")
            return
        }
        withFiles(fallback = Unit) {
            fileOf(profile, entry.kind, entry.id)?.let { file ->
                files.write(file, entry.toHeader(), content)
                files.shrinkTo(limits.total)
            }
        }
    }

    override suspend fun headers(
        profile: Profile,
        kind: KeptKind<*>,
    ): List<KeptHeader> =
        withFiles(fallback = emptyList()) {
            val all = folders.ofOwner(profile)?.listFiles().orEmpty()
            all.mapNotNull(files::header).filter { it.kind == kind.name && it.version == kind.version }
        }

    override suspend fun delete(
        profile: Profile,
        kind: KeptKind<*>,
        id: String,
    ) {
        withFiles(fallback = Unit) { fileOf(profile, kind, id)?.let(files::delete) }
    }

    override suspend fun deleteAll(profile: ProfileId) {
        withFiles(fallback = Unit) { folders.deleteAll(profile) }
    }

    override suspend fun deleteAll() {
        withFiles(fallback = Unit) { folders.deleteAll() }
    }

    override suspend fun size(): Long = withFiles(fallback = 0) { folders.allFiles().sumOf { it.length() } }

    override suspend fun forget(
        profile: ProfileId,
        end: ProfileEnd,
    ) {
        if (end != ProfileEnd.SESSION_ENDED) deleteAll(profile)
    }

    private suspend fun <T> withFiles(
        fallback: T,
        work: suspend () -> T,
    ): T =
        withContext(disk) {
            lock.withLock {
                try {
                    if (!isAgeChecked) files.deleteBefore(clock.instant() - limits.age)
                    isAgeChecked = true
                    work()
                } catch (exception: IOException) {
                    fallback.also { logger.warn("The kept data is not available", exception) }
                }
            }
        }

    private suspend fun fileOf(
        profile: Profile,
        kind: KeptKind<*>,
        id: String,
    ): File? = folders.ofOwner(profile)?.let { folders.fileOf(it, kind, id) }
}
