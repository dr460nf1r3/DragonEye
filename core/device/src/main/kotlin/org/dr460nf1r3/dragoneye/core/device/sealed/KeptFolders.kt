package org.dr460nf1r3.dragoneye.core.device.sealed

import org.dr460nf1r3.dragoneye.core.device.digestOf
import org.dr460nf1r3.dragoneye.core.kept.KeptKind
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Profile
import java.io.File

/**
 * The places of the kept entries in the root. A server gives the IDs and the login name, so the names are only
 * digests.
 *
 * [ownerOf] gives null after the end of a session, and for a profile that has another Grafana now. The entries then
 * stay, but nobody can read or save one. The next owner of the profile deletes the ones of somebody else.
 */
internal class KeptFolders(
    root: File,
    logger: Logger,
    delete: (File) -> Boolean = File::deleteRecursively,
    val ownerOf: suspend (Profile) -> String?,
) : OwnedFolders(root, logger, delete) {
    /** Call it in the lock of the write, so a write cannot come after the [deleteAll] of a sign-out. */
    suspend fun ofOwner(profile: Profile): File? = ownerOf(profile)?.let { ofOwner(profile.id, it) }

    suspend fun fileOf(
        profile: Profile,
        kind: KeptKind<*>,
        id: String,
    ): File? = ofOwner(profile)?.let { File(it, digestOf("${kind.name}\n$id")) }
}
