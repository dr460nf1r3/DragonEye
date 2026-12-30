package org.dr460nf1r3.dragoneye.core.device.settings

import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.dr460nf1r3.dragoneye.core.kept.OfflineStore
import org.dr460nf1r3.dragoneye.core.kept.ProfileOffline
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.PendingEnd
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileOwners
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.ownerOf

private const val CONTENT = "settings of the refresh in the background"

internal class FileOfflineStore(
    private val file: DataStore<StoredOffline>,
    private val owners: ProfileOwners,
    private val profiles: ProfileStore,
    private val pending: Flow<Set<PendingEnd>>,
    private val logger: Logger,
) : OfflineStore,
    ProfileData {
    val saved =
        SavedStates(file, logger, StoredOffline::profiles) { stored, states -> stored.copy(profiles = states) }
    override val enabled: Flow<Boolean> = file.data.map { it.isOn }.distinctUntilChanged()

    override suspend fun setEnabled(value: Boolean): Outcome<Unit> =
        file.save(logger, "settings of the offline data") { it.copy(isOn = value) }

    override fun state(profile: ProfileId): Flow<ProfileOffline> =
        combine(file.data, pending) { stored, ends ->
            val state = stored.profiles[profile] ?: ProfileOffline()
            if (ends.endsOf(profile).isEmpty()) state else state.withoutRun()
        }.distinctUntilChanged()

    override suspend fun updateState(
        profile: ProfileId,
        change: (ProfileOffline) -> ProfileOffline,
    ): Outcome<Unit> =
        file.saveOf(
            profile = profile,
            profiles = profiles,
            logger = logger,
            content = CONTENT,
        ) { it.changed(profile, change) }

    private fun StoredOffline.changed(
        profile: ProfileId,
        change: (ProfileOffline) -> ProfileOffline,
    ) = copy(profiles = profiles + (profile to change(profiles[profile] ?: ProfileOffline())))

    override suspend fun note(
        profile: Profile,
        owner: String,
        change: (ProfileOffline) -> ProfileOffline,
    ): Outcome<Unit> {
        var isOwner = true
        val saved =
            file.save(logger, CONTENT) { stored ->
                isOwner = owners.ownerOf(profile) == owner
                if (isOwner) stored.changed(profile.id, change) else stored
            }
        return if (isOwner) saved else Outcome.Failure(StackError.SignedOut)
    }

    /** The next user can be another one, so only the choices stay. The next list of dashboards tells the stars. */
    override suspend fun forget(
        profile: ProfileId,
        end: ProfileEnd,
    ): Outcome<Unit> =
        file.save(logger, CONTENT) { stored ->
            val left =
                when (end) {
                    ProfileEnd.DELETED -> null
                    ProfileEnd.SIGNED_OUT, ProfileEnd.SESSION_ENDED, ProfileEnd.MOVED -> stored.profiles[profile]
                }
            stored.copy(profiles = stored.profiles - profile + listOfNotNull(left).map { profile to it.withoutRun() })
        }

    private fun ProfileOffline.withoutRun() = copy(hasStars = false, lastRun = null)
}
