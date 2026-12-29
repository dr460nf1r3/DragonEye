package org.dr460nf1r3.dragoneye.feature.notifications

import org.dr460nf1r3.dragoneye.core.model.OwnProfile
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.notify.PushDistributor
import org.dr460nf1r3.dragoneye.core.notify.PushWay
import org.dr460nf1r3.dragoneye.feature.notifications.overview.NotificationSettingsViewModel
import org.dr460nf1r3.dragoneye.feature.notifications.overview.SettingsChanges
import org.dr460nf1r3.dragoneye.feature.notifications.profile.ProfileSettingsReader
import org.dr460nf1r3.dragoneye.feature.notifications.profile.PushServices
import org.dr460nf1r3.dragoneye.feature.notifications.rules.RuleReader
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppLockSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakePushDistributors
import org.dr460nf1r3.dragoneye.testing.fakes.FakePushTransport
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSurfaceStore
import org.dr460nf1r3.dragoneye.testing.fakes.own

/** The view model on top of the fakes. */
internal class SettingsEnvironment(
    vararg profiles: Profile = arrayOf(PUSHED),
    installed: List<PushDistributor> = listOf(NTFY, SUNUP),
) {
    val profiles = FakeProfileStore(*profiles)
    val store = FakeNotificationStore()
    val alerts = FakeAlertSource()
    val appLock = FakeAppLockSettings()
    val surfaces = FakeSurfaceStore()
    val distributors = FakePushDistributors(*installed.toTypedArray())

    /** What a sync would do at each call, which proves that the change was saved before it. */
    val onChanged = mutableListOf<() -> Unit>()
    var changes = 0
        private set

    private val push =
        PushServices(PushWay.entries.map { FakePushTransport(it) }.toSet(), distributors) {
            changes += 1
            onChanged.forEach { it() }
        }

    fun open(own: OwnProfile = profiles.own()) =
        NotificationSettingsViewModel(
            own = own,
            changes = SettingsChanges(own, store),
            rules = RuleReader(store = store, appLock = appLock, surfaces = surfaces),
            reader = ProfileSettingsReader(store, alerts, push),
            push = push,
        )
}
