package org.dr460nf1r3.dragoneye.core.device.sealed

import org.dr460nf1r3.dragoneye.core.device.settings.digestOf
import org.dr460nf1r3.dragoneye.core.kept.KeptKind
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import java.io.File

/**
 * The places of the kept entries in the [root]. A server gives the IDs and the login name, so the names are only
 * digests.
 *
 * [ownerOf] gives null after the end of a session, and for a profile that has another Grafana now. The entries then
 * stay, but nobody can read or save one. The next owner of the profile deletes the ones of somebody else.
 */
internal class KeptFolders(
    private val root: File,
    private val logger: Logger,
    private val delete: (File) -> Boolean = File::deleteRecursively,
    val ownerOf: suspend (Profile) -> String?,
) {
    /** Call it in the lock of the write, so a write cannot come after the [deleteAll] of a sign-out. */
    suspend fun ofOwner(profile: Profile): File? {
        val owner = ownerOf(profile) ?: return null
        val all = folderOf(profile.id)
        val own = File(all, digestOf(owner))
        val others = all.listFiles().orEmpty().filter { it != own }
        others.forEach(::deleteCompletely)
        return own
    }

    suspend fun fileOf(
        profile: Profile,
        kind: KeptKind<*>,
        id: String,
    ): File? = ofOwner(profile)?.let { File(it, digestOf("${kind.name}\n$id")) }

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
