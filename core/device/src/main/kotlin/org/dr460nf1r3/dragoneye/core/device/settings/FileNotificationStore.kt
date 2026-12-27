package org.dr460nf1r3.dragoneye.core.device.settings

import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.NotificationRules
import org.dr460nf1r3.dragoneye.core.notify.NotificationStore
import org.dr460nf1r3.dragoneye.core.notify.ProfileNotifications

internal class FileNotificationStore(
    private val file: DataStore<StoredNotifications>,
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
    ): Outcome<Unit> =
        file.save(logger, "notifications of a profile") { stored ->
            val state = change(stored.profiles[profile] ?: ProfileNotifications())
            stored.copy(profiles = stored.profiles + (profile to state))
        }

    suspend fun delete(profile: ProfileId) {
        file.updateData { it.copy(profiles = it.profiles - profile) }
    }
}
