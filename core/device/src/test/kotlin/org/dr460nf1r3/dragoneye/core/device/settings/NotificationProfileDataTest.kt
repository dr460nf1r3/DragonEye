package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.notify.ProfileNotifications

/** The user can also change the rules without a session. `ShownNotifications` checks the owner of an alert. */
internal class NotificationProfileDataTest : SettingsProfileDataTest(setOf(ProfileEnd.DELETED)) {
    override val data by lazy { FileNotificationStore(files.notifications(), profiles, logger) }

    override suspend fun write(profile: Profile) {
        data.updateState(profile.id) { it.copy(receivers = setOf("phone")) }
    }

    override suspend fun hasData(profile: Profile): Boolean = data.state(profile.id).first() != ProfileNotifications()
}
