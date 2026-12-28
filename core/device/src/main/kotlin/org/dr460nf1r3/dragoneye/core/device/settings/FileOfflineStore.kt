package org.dr460nf1r3.dragoneye.core.device.settings

import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.dr460nf1r3.dragoneye.core.kept.OfflineStore
import org.dr460nf1r3.dragoneye.core.kept.ProfileOffline
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore

internal class FileOfflineStore(
    private val file: DataStore<StoredOffline>,
    private val profiles: ProfileStore,
    private val logger: Logger,
) : OfflineStore,
    ProfileData {
    override val enabled: Flow<Boolean> = file.data.map { it.isOn }.distinctUntilChanged()

    override suspend fun setEnabled(value: Boolean): Outcome<Unit> =
        file.save(logger, "settings of the offline data") { it.copy(isOn = value) }

    override fun state(profile: ProfileId): Flow<ProfileOffline> =
        file.data.map { it.profiles[profile] ?: ProfileOffline() }.distinctUntilChanged()

    override suspend fun updateState(
        profile: ProfileId,
        change: (ProfileOffline) -> ProfileOffline,
    ): Outcome<Unit> =
        file.saveOf(
            profile = profile,
            profiles = profiles,
            logger = logger,
            content = "settings of the refresh in the background",
        ) { stored ->
            val state = change(stored.profiles[profile] ?: ProfileOffline())
            stored.copy(profiles = stored.profiles + (profile to state))
        }

    /** The next user can be another one, so only the choices stay. The next list of dashboards tells the stars. */
    override suspend fun forget(
        profile: ProfileId,
        end: ProfileEnd,
    ) {
        when (end) {
            ProfileEnd.DELETED -> {
                file.updateData { it.copy(profiles = it.profiles - profile) }
            }

            ProfileEnd.SIGNED_OUT, ProfileEnd.SESSION_ENDED, ProfileEnd.MOVED -> {
                updateState(profile) { it.copy(hasStars = false, lastRun = null) }
            }
        }
    }
}
