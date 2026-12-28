package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.auth.loginNames
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationDisplay
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationStore
import org.dr460nf1r3.dragoneye.testing.fakes.contract.ProfileDataContract

/** The store deletes the state of a removed profile itself. */
class ShownProfileDataTest : ProfileDataContract(ProfileEnd.entries.toSet() - ProfileEnd.DELETED) {
    private val store = FakeNotificationStore(profiles)
    override val data =
        ShownNotifications(
            store = store,
            display = FakeNotificationDisplay(),
            profiles = profiles,
            isSignedIn = { sessions.loginNames(it).first() != null },
        )

    override suspend fun write(profile: Profile) {
        data.change(profile) {
            store.updateState(profile.id) { it.copy(waiting = RefreshScope.Alerts(setOf(Fingerprint("Disk")))) }
        }
    }

    override suspend fun hasData(profile: Profile): Boolean =
        store.state(profile.id).first().waiting is RefreshScope.Alerts
}
