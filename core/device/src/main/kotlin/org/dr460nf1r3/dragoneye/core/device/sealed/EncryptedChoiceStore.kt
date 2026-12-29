package org.dr460nf1r3.dragoneye.core.device.sealed

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.auth.JsonDataSerializer
import org.dr460nf1r3.dragoneye.core.auth.SealedStorage
import org.dr460nf1r3.dragoneye.core.dashboard.ChoiceStore
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.device.settings.save
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileOwners
import org.dr460nf1r3.dragoneye.core.model.ownerOf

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
    ): Outcome<Unit> =
        when (end) {
            ProfileEnd.SESSION_ENDED -> Outcome.Success(Unit)
            ProfileEnd.DELETED, ProfileEnd.SIGNED_OUT, ProfileEnd.MOVED -> save { StoredChoices(it.profiles - profile) }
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
        file.save(logger, "choices of the variables", change)
}
