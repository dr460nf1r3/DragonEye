package org.dr460nf1r3.dragoneye.core.device.sealed

import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import java.io.File
import java.security.MessageDigest

/**
 * The places of the snapshots in the [root]. A server gives the UID and the login name, so the names are only digests.
 *
 * [userOf] gives null after the end of a session. The snapshots then stay, but nobody can read or save one. The next
 * user of the profile deletes the ones of somebody else.
 */
internal class SnapshotFolders(
    private val root: File,
    private val logger: Logger,
    private val userOf: suspend (ProfileId) -> String?,
) {
    /** Call it in the lock of the write, so a write cannot come after the [deleteAll] of a sign-out. */
    suspend fun ofUser(profile: ProfileId): File? {
        val user = userOf(profile) ?: return null
        val all = folderOf(profile)
        val own = File(all, digest(user))
        val others = all.listFiles().orEmpty().filter { it != own }
        others.forEach(::deleteCompletely)
        return own
    }

    fun fileOf(
        folder: File,
        uid: String,
    ): File = File(folder, digest(uid))

    /** A part of the encryption, so a file is not valid in the place of another one. */
    fun contextOf(file: File): ByteArray = file.relativeTo(root).invariantSeparatorsPath.toByteArray()

    fun deleteAll(profile: ProfileId) = deleteCompletely(folderOf(profile))

    private fun deleteCompletely(folder: File) {
        if (!folder.deleteRecursively()) logger.warn("Some snapshots of a profile were not deleted")
    }

    private fun folderOf(profile: ProfileId) = File(root, digest(profile.value))

    private fun digest(text: String): String =
        MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).toHexString()
}
