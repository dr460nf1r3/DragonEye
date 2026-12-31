package org.dr460nf1r3.dragoneye.core.device.share

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.dr460nf1r3.dragoneye.core.device.settings.outcomeOf
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileOwners
import org.dr460nf1r3.dragoneye.core.model.SharedFile
import org.dr460nf1r3.dragoneye.core.model.SharedFiles
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.ownerOf
import java.io.File
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.util.UUID
import kotlin.time.toKotlinDuration

// An app that uploads a file can wait for the network or for the user.
internal val SHARE_AGE: Duration = Duration.ofHours(1)
private const val LONGEST_NAME = 60
private val OTHER_SIGNS = Regex("""[^\p{L}\p{N}._-]+""")

/**
 * One folder in the [place] for each file, so that a receiver sees the name that the user expects and never the file
 * before.
 */
internal class CachedShares(
    private val place: Place,
    private val owners: ProfileOwners,
    private val clock: Clock,
    private val logger: Logger,
    private val scope: CoroutineScope,
    private val disk: CoroutineDispatcher = Dispatchers.IO,
) : SharedFiles,
    ProfileData {
    private val lock = Mutex()

    /** The [addressOf] a file in the [root] is the one that another app opens. */
    data class Place(
        val root: File,
        val addressOf: (File) -> String,
    )

    override suspend fun save(
        profile: Profile,
        file: SharedFile,
    ): Outcome<String> =
        onDisk {
            deleteOldFolders()
            if (owners.ownerOf(profile) == null) {
                Outcome.Failure(StackError.StorageFailed)
            } else {
                outcomeOf(logger, "shared files") { place.addressOf(write(file)) }.also {
                    scope.launch { deleteLater() }
                }
            }
        }

    /** The process can end before the time of a file is over, so its next start calls this. */
    suspend fun deleteOld(): Unit = onDisk { deleteOldFolders() }

    // The address of a file must not tell a receiver its profile, so nobody knows here whose file it is.
    override suspend fun forget(
        profile: ProfileId,
        end: ProfileEnd,
    ): Outcome<Unit> =
        onDisk {
            if (place.root.deleteRecursively()) Outcome.Success(Unit) else Outcome.Failure(StackError.StorageFailed)
        }

    private suspend fun deleteLater() {
        delay(SHARE_AGE.toKotlinDuration())
        deleteOld()
    }

    private fun write(file: SharedFile): File {
        val folder = File(place.root, UUID.randomUUID().toString())
        folder.mkdirs()
        folder.setLastModified(clock.millis())
        val target = File(folder, file.name.toFileName())
        try {
            target.outputStream().buffered().use(file.write)
        } catch (failure: IOException) {
            folder.deleteRecursively()
            throw failure
        }
        folder.setLastModified(clock.millis())
        return target
    }

    // The clock can go back, and then a file must not stay until its old time comes again.
    private fun deleteOldFolders() {
        val now = clock.millis()
        place.root
            .listFiles()
            .orEmpty()
            .filter { now - it.lastModified() !in 0 until SHARE_AGE.toMillis() }
            .forEach { it.deleteRecursively() }
    }

    private suspend fun <T> onDisk(work: suspend () -> T): T = withContext(disk) { lock.withLock { work() } }
}

// A title comes from a server, so it could also have a path in it.
internal fun String.toFileName(): String {
    val end = substringAfterLast('.', missingDelimiterValue = "")
    val start = substringBeforeLast('.').replace(OTHER_SIGNS, "_").trim('_', '.').take(LONGEST_NAME)
    return "${start.ifEmpty { "DragonEye" }}.$end"
}
