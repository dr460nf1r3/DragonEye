package org.dr460nf1r3.dragoneye.core.device.sealed

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.auth.JsonDataSerializer
import org.dr460nf1r3.dragoneye.core.auth.SealedStorage
import org.dr460nf1r3.dragoneye.core.dashboard.ChoiceStore
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.device.settings.save
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** One encrypted file for all profiles, because a value can be the name of a host. */
internal class EncryptedChoiceStore(
    storage: SealedStorage,
    private val logger: Logger,
) : ChoiceStore {
    private val file = storage.open("choices", JsonDataSerializer(StoredChoices.serializer(), StoredChoices()))

    override suspend fun read(
        profile: ProfileId,
        uid: String,
    ): VariableSelection? =
        file.data
            .first()
            .profiles[profile]
            ?.get(uid)

    override suspend fun write(
        profile: ProfileId,
        uid: String,
        selection: VariableSelection,
    ) {
        change { it.with(profile = profile, uid = uid, selection = selection) }
    }

    override suspend fun delete(
        profile: ProfileId,
        uid: String,
    ) {
        change { it.without(profile = profile, uid = uid) }
    }

    override suspend fun deleteAll(profile: ProfileId) {
        file.updateData { StoredChoices(it.profiles - profile) }
    }

    // The user can work without a kept choice, so the log is sufficient.
    private suspend fun change(change: (StoredChoices) -> StoredChoices) {
        file.save(logger, "choices of the variables", change)
    }
}
