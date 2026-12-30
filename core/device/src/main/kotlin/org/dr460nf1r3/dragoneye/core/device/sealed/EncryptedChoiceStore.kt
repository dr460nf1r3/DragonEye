package org.dr460nf1r3.dragoneye.core.device.sealed

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.auth.JsonDataSerializer
import org.dr460nf1r3.dragoneye.core.auth.SealedStorage
import org.dr460nf1r3.dragoneye.core.dashboard.ChoiceStore
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.device.settings.read
import org.dr460nf1r3.dragoneye.core.device.settings.save
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileOwners
import org.dr460nf1r3.dragoneye.core.model.ownerOf
import org.dr460nf1r3.dragoneye.core.model.then

/**
 * One encrypted file for all profiles, because a value can be the name of a host. The [owners] give null after the end
 * of a session. The choices then stay, but nobody can read or change them until the same user is back. The first
 * choice of another user replaces them.
 */
internal class EncryptedChoiceStore(
    storage: SealedStorage,
    private val logger: Logger,
    private val owners: ProfileOwners,
) : ChoiceStore,
    ProfileData {
    private val file = storage.open("choices", JsonDataSerializer(StoredChoices.serializer(), StoredChoices()))

    override suspend fun read(
        profile: Profile,
        uid: String,
    ): VariableSelection? {
        val user = owners.ownerOf(profile)
        val stored = file.data.first().profiles[profile.id]
        return stored?.takeIf { it.user == user }?.run { dashboards[uid] }
    }

    override suspend fun write(
        profile: Profile,
        uid: String,
        selection: VariableSelection,
    ) = change(profile) { it.with(uid, selection) }

    override suspend fun delete(
        profile: Profile,
        uid: String,
    ) = change(profile) { it.copy(dashboards = it.dashboards - uid) }

    override suspend fun forget(
        profile: ProfileId,
        end: ProfileEnd,
    ): Outcome<Unit> = if (deletesChoices(end)) save { StoredChoices(it.profiles - profile) } else Outcome.Success(Unit)

    /** The choices of the [profile] with the digest of their user, or null if a pending one of [ends] deletes them. */
    suspend fun user(
        profile: ProfileId,
        ends: List<ProfileEnd>,
    ): Outcome<StoredChoices.OfUser?> =
        file.data.read(logger, CONTENT).then { stored ->
            Outcome.Success(stored.profiles[profile]?.takeIf { ends.none(::deletesChoices) })
        }

    suspend fun addUser(
        profile: ProfileId,
        choices: StoredChoices.OfUser,
    ): Outcome<Unit> = save { StoredChoices(it.profiles + (profile to choices)) }

    private fun deletesChoices(end: ProfileEnd): Boolean =
        when (end) {
            ProfileEnd.SESSION_ENDED -> false
            ProfileEnd.DELETED, ProfileEnd.SIGNED_OUT, ProfileEnd.MOVED -> true
        }

    // The user is read in the change, so a write cannot come after the deletion of a sign-out.
    private suspend fun change(
        profile: Profile,
        change: (StoredChoices.OfUser) -> StoredChoices.OfUser,
    ) {
        save { stored ->
            owners.ownerOf(profile)?.let { user ->
                val own = stored.profiles[profile.id]?.takeIf { it.user == user } ?: StoredChoices.OfUser(user)
                StoredChoices(stored.profiles + (profile.id to change(own)))
            } ?: stored
        }
    }

    // The user can work without a kept choice, so the log is sufficient.
    private suspend fun save(change: suspend (StoredChoices) -> StoredChoices): Outcome<Unit> =
        file.save(logger, CONTENT, change)

    private companion object {
        const val CONTENT = "choices of the variables"
    }
}
