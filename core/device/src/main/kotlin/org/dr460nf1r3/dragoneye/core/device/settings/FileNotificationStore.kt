package org.dr460nf1r3.dragoneye.core.device.settings

import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.PendingEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.notify.NotificationRules
import org.dr460nf1r3.dragoneye.core.notify.NotificationStore
import org.dr460nf1r3.dragoneye.core.notify.ProfileNotifications
import org.dr460nf1r3.dragoneye.core.notify.withoutAlerts

private const val CONTENT = "notifications of a profile"

/** The [profiles] are the stored ones, because a store that deletes the state with its profile needs this one. */
internal class FileNotificationStore(
    private val file: DataStore<StoredNotifications>,
    private val profiles: ProfileStore,
    private val pending: Flow<Set<PendingEnd>>,
    private val logger: Logger,
) : NotificationStore,
    ProfileData {
    val saved =
        SavedStates(file, logger, StoredNotifications::profiles) { stored, states ->
            stored.copy(profiles = states)
        }
    override val rules: Flow<NotificationRules> = file.data.map { it.rules }.distinctUntilChanged()

    override suspend fun updateRules(change: (NotificationRules) -> NotificationRules): Outcome<Unit> =
        file.save(logger, "rules of the notifications") { it.copy(rules = change(it.rules)) }

    override fun state(profile: ProfileId): Flow<ProfileNotifications> =
        combine(file.data, pending) { stored, ends ->
            val state = stored.profiles[profile] ?: ProfileNotifications()
            if (ends.endsOf(profile).isEmpty()) state else state.withoutAlerts()
        }.distinctUntilChanged()

    override suspend fun updateState(
        profile: ProfileId,
        change: (ProfileNotifications) -> ProfileNotifications,
    ): Outcome<Unit> =
        file.saveOf(
            profile = profile,
            profiles = profiles,
            logger = logger,
            content = CONTENT,
        ) { stored ->
            val state = change(stored.profiles[profile] ?: ProfileNotifications())
            stored.copy(profiles = stored.profiles + (profile to state))
        }

    /** The other ends leave the choices of the user. `ShownNotifications` takes the alerts out of the state. */
    override suspend fun forget(
        profile: ProfileId,
        end: ProfileEnd,
    ): Outcome<Unit> =
        when (end) {
            ProfileEnd.DELETED -> {
                file.save(logger, CONTENT) { it.copy(profiles = it.profiles - profile) }
            }

            ProfileEnd.SIGNED_OUT, ProfileEnd.SESSION_ENDED, ProfileEnd.MOVED -> {
                Outcome.Success(Unit)
            }
        }
}
