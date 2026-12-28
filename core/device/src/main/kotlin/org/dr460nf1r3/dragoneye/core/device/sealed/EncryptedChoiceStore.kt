package org.dr460nf1r3.dragoneye.core.device.sealed

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.auth.JsonDataSerializer
import org.dr460nf1r3.dragoneye.core.auth.SealedStorage
import org.dr460nf1r3.dragoneye.core.dashboard.ChoiceStore
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.device.settings.save
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/**
 * One encrypted file for all profiles, because a value can be the name of a host. [userOf] gives null after the end
 * of a session. The choices then stay, but nobody can read or change them until the same user is back. The first
 * choice of another user replaces them.
 */
internal class EncryptedChoiceStore(
    storage: SealedStorage,
    private val logger: Logger,
    private val userOf: suspend (ProfileId) -> String?,
) : ChoiceStore {
    private val file = storage.open("choices", JsonDataSerializer(StoredChoices.serializer(), StoredChoices()))

    override suspend fun read(
        profile: ProfileId,
        uid: String,
    ): VariableSelection? {
        val user = userOf(profile)
        val stored = file.data.first().profiles[profile]
        return stored?.takeIf { it.user == user }?.run { dashboards[uid] }
    }

    override suspend fun write(
        profile: ProfileId,
        uid: String,
        selection: VariableSelection,
    ) = change(profile) { it.with(uid, selection) }

    override suspend fun delete(
        profile: ProfileId,
        uid: String,
    ) = change(profile) { it.copy(dashboards = it.dashboards - uid) }

    override suspend fun deleteAll(profile: ProfileId) = change { StoredChoices(it.profiles - profile) }

    // The user is read in the change, so a write cannot come after the deletion of a sign-out.
    private suspend fun change(
        profile: ProfileId,
        change: (StoredChoices.OfUser) -> StoredChoices.OfUser,
    ) = change { stored ->
        userOf(profile)?.let { user ->
            val own = stored.profiles[profile]?.takeIf { it.user == user } ?: StoredChoices.OfUser(user)
            StoredChoices(stored.profiles + (profile to change(own)))
        } ?: stored
    }

    // The user can work without a kept choice, so the log is sufficient.
    private suspend fun change(change: suspend (StoredChoices) -> StoredChoices) {
        file.save(logger, "choices of the variables", change)
    }
}
