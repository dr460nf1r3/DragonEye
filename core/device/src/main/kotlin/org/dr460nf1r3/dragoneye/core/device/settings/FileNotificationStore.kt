package org.dr460nf1r3.dragoneye.core.device.settings

import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.notify.NotificationRules
import org.dr460nf1r3.dragoneye.core.notify.NotificationStore
import org.dr460nf1r3.dragoneye.core.notify.ProfileNotifications

/** The [profiles] are the stored ones, because a store that deletes the state with its profile needs this one. */
internal class FileNotificationStore(
    private val file: DataStore<StoredNotifications>,
    private val profiles: ProfileStore,
    private val logger: Logger,
) : NotificationStore {
    override val rules: Flow<NotificationRules> = file.data.map { it.rules }.distinctUntilChanged()

    override suspend fun updateRules(change: (NotificationRules) -> NotificationRules): Outcome<Unit> =
        file.save(logger, "rules of the notifications") { it.copy(rules = change(it.rules)) }

    override fun state(profile: ProfileId): Flow<ProfileNotifications> =
        file.data.map { it.profiles[profile] ?: ProfileNotifications() }.distinctUntilChanged()

    override suspend fun updateState(
        profile: ProfileId,
        change: (ProfileNotifications) -> ProfileNotifications,
    ): Outcome<Unit> {
        var isKnown = true
        val saved =
            file.save(logger, "notifications of a profile") { stored ->
                isKnown = profiles.profiles.first().any { it.id == profile }
                if (isKnown) {
                    val state = change(stored.profiles[profile] ?: ProfileNotifications())
                    stored.copy(profiles = stored.profiles + (profile to state))
                } else {
                    stored
                }
            }
        return if (isKnown) saved else Outcome.Failure(StackError.StorageFailed)
    }

    suspend fun delete(profile: ProfileId) {
        file.updateData { it.copy(profiles = it.profiles - profile) }
    }
}
