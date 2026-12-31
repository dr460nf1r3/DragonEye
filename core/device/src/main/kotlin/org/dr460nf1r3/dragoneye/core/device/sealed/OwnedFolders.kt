package org.dr460nf1r3.dragoneye.core.device.sealed

import org.dr460nf1r3.dragoneye.core.device.digestOf
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import java.io.File

/** One folder for each profile in the [root], with one folder for its owner. The names are only digests. */
internal open class OwnedFolders(
    private val root: File,
    private val logger: Logger,
    private val delete: (File) -> Boolean = File::deleteRecursively,
) {
    /** Deletes what somebody else left. Call it in the lock of the write and with the owner of this moment. */
    fun ofOwner(
        profile: ProfileId,
        owner: String,
    ): File {
        val all = folderOf(profile)
        val own = File(all, digestOf(owner))
        val others = all.listFiles().orEmpty().filter { it != own }
        others.forEach(::deleteCompletely)
        return own
    }

    /** A part of the encryption, so a file is not valid in the place of another one. */
    fun placeOf(file: File): ByteArray = file.relativeTo(root).invariantSeparatorsPath.toByteArray()

    /** The entries of all profiles. */
    fun allFiles(): List<File> = root.walk().filter { it.isFile }.toList()

    fun deleteAll(profile: ProfileId): Outcome<Unit> = deleteCompletely(folderOf(profile))

    fun deleteAll(): Outcome<Unit> = deleteCompletely(root)

    private fun deleteCompletely(folder: File): Outcome<Unit> {
        if (delete(folder)) return Outcome.Success(Unit)
        logger.warn("Some kept data of a profile was not deleted")
        return Outcome.Failure(StackError.StorageFailed)
    }

    private fun folderOf(profile: ProfileId) = File(root, digestOf(profile.value))
}
