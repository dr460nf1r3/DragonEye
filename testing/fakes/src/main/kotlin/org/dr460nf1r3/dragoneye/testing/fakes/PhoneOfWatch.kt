package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.alerts.ObservedAlertSource
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.notify.NotificationActions
import org.dr460nf1r3.dragoneye.core.wear.WatchActions
import org.dr460nf1r3.dragoneye.core.wear.WatchFollower
import org.dr460nf1r3.dragoneye.core.wear.WatchItems
import org.dr460nf1r3.dragoneye.core.wear.WatchOutlet
import org.dr460nf1r3.dragoneye.core.wear.WatchPermission
import org.dr460nf1r3.dragoneye.core.wear.WatchPublisher
import org.dr460nf1r3.dragoneye.core.wear.WatchRefresh
import org.dr460nf1r3.dragoneye.core.wear.WatchRequests
import org.dr460nf1r3.dragoneye.core.wear.WatchSources
import java.time.Clock

/** The classes of the phone in `core:wear`, wired as the app wires them. */
class PhoneOfWatch(
    private val profiles: ProfileStore,
    outlet: WatchOutlet,
    server: AlertSource,
    private val clock: Clock,
) {
    val lock = FakeAppLockSettings()
    val notifications = FakeNotificationStore()
    val silences = FakeSilenceControl()
    val queue = FakeRefreshQueue()

    val logins = FakeProfileLogins()
    val items = WatchItems(outlet)

    private val sources = WatchSources(profiles, lock, logins)
    private val publisher = WatchPublisher(items, sources, clock)
    val alerts = ObservedAlertSource(server, setOf(publisher))
    val follower = WatchFollower(publisher, alerts)
    private val log = FakeActionLog()
    private val refresh = WatchRefresh(alerts, publisher, queue)
    private val permission = WatchPermission(lock, notifications)
    private val notificationActions = NotificationActions(alerts, silences, clock) { Outcome.Success("Dragon") }

    var requests = newRequests()
        private set

    /** Only the files and what the server has survive the end of the process. */
    fun restart() {
        requests = newRequests()
    }

    private fun newRequests() = WatchRequests(profiles, newActions(), refresh)

    private fun newActions() =
        WatchActions(
            profiles = profiles,
            permission = permission,
            actions = notificationActions,
            log = log,
            clock = clock,
        )
}
