package org.dr460nf1r3.dragoneye.core.device.sealed

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import org.dr460nf1r3.dragoneye.core.auth.JsonDataSerializer
import org.dr460nf1r3.dragoneye.core.auth.SealedStorage
import org.dr460nf1r3.dragoneye.core.dashboard.RecentDashboardStore
import org.dr460nf1r3.dragoneye.core.dashboard.model.RecentDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.withNewest
import org.dr460nf1r3.dragoneye.core.device.settings.save
import org.dr460nf1r3.dragoneye.core.device.settings.whenReadable
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileOwners
import org.dr460nf1r3.dragoneye.core.model.ownerOf

private const val CONTENT = "recent"

/** One encrypted file for all profiles, because a UID can have the name of a customer or of a host. */
internal class EncryptedRecentStore(
    storage: SealedStorage,
    private val logger: Logger,
    private val owners: ProfileOwners,
) : RecentDashboardStore,
    ProfileData {
    private val file = storage.open(CONTENT, JsonDataSerializer(StoredRecent.serializer(), StoredRecent()))
    private val stored = file.data.whenReadable(logger, CONTENT, StoredRecent())

    override fun recent(profile: Profile): Flow<List<RecentDashboard>> =
        combine(stored, owners.owner(profile)) { all, owner -> all.dashboardsOf(profile.id, owner) }
            .distinctUntilChanged()

    override suspend fun add(
        profile: Profile,
        dashboard: RecentDashboard,
    ) = change(profile) { it.withNewest(dashboard) }

    override suspend fun clear(profile: Profile) = change(profile) { emptyList() }

    /** The same user can come back after the end of a session, and nobody else gets the entries until then. */
    override suspend fun forget(
        profile: ProfileId,
        end: ProfileEnd,
    ): Outcome<Unit> =
        when (end) {
            ProfileEnd.SESSION_ENDED -> Outcome.Success(Unit)
            ProfileEnd.DELETED, ProfileEnd.SIGNED_OUT, ProfileEnd.MOVED -> save { StoredRecent(it.profiles - profile) }
        }

    // The owner is read in the change, so an opening cannot be written after the deletion of a sign-out.
    private suspend fun change(
        profile: Profile,
        change: (List<RecentDashboard>) -> List<RecentDashboard>,
    ) {
        save { stored ->
            owners.ownerOf(profile)?.let { owner ->
                val changed = StoredRecent.OfOwner(owner, change(stored.dashboardsOf(profile.id, owner)))
                StoredRecent(stored.profiles + (profile.id to changed))
            } ?: stored
        }
    }

    private suspend fun save(change: suspend (StoredRecent) -> StoredRecent): Outcome<Unit> =
        file.save(logger, CONTENT, change)
}
