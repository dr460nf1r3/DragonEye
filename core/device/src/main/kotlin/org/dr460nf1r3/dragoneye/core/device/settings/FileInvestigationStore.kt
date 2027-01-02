package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.auth.JsonDataSerializer
import org.dr460nf1r3.dragoneye.core.auth.SealedStorage
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.InvestigationStore
import org.dr460nf1r3.dragoneye.core.notify.ProfileInvestigations

/**
 * All profiles share an encrypted file, because there are only a few investigations at a time. They go with the
 * notifications, which no end of a session keeps.
 */
internal class FileInvestigationStore(
    storage: SealedStorage,
    logger: Logger,
    owners: StoredProfileOwners,
) : InvestigationStore,
    ProfileData {
    private val file =
        OwnedFile(
            file = storage.open(CONTENT, JsonDataSerializer(StoredInvestigations.serializer(), StoredInvestigations())),
            content = CONTENT,
            empty = StoredInvestigations(),
            logger = logger,
            owners = owners,
        )

    override fun state(profile: ProfileId): Flow<ProfileInvestigations> =
        file.valueOf(profile, nothing = ProfileInvestigations()) { stored, user -> stored.ofUser(profile, user) }

    override suspend fun updateState(
        profile: ProfileId,
        change: (ProfileInvestigations) -> ProfileInvestigations,
    ): Outcome<Unit> =
        file.update(profile) { stored, user ->
            val changed = StoredInvestigations.OfUser(user, change(stored.ofUser(profile, user)))
            StoredInvestigations(stored.profiles + (profile to changed))
        }

    override suspend fun forget(
        profile: ProfileId,
        end: ProfileEnd,
    ): Outcome<Unit> = end.endSession { file.save { StoredInvestigations(it.profiles - profile) } }

    private companion object {
        const val CONTENT = "investigations"
    }
}
