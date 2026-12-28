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
    private val outlet: WatchOutlet,
    private val server: AlertSource,
    private val clock: Clock,
) {
    val lock = FakeAppLockSettings()
    val notifications = FakeNotificationStore()
    val silences = FakeSilenceControl()
    val queue = FakeRefreshQueue()
    val logins = FakeProfileLogins()
    val log = FakeActionLog()
    val debts = FakeWatchDebts()

    private var process = Process()
    val items get() = process.items
    val alerts get() = process.alerts
    val follower get() = process.follower
    val requests get() = process.requests

    /** Only the files, the settings, the items and what the server has survive the end of the process. */
    fun restart() {
        process = Process()
    }

    private inner class Process {
        val items = WatchItems(outlet, debts)
        private val publisher = WatchPublisher(items, WatchSources(profiles, lock, logins), clock)
        val alerts = ObservedAlertSource(server, setOf(publisher))
        val follower = WatchFollower(publisher, alerts)
        private val actions =
            WatchActions(
                profiles = profiles,
                permission = WatchPermission(lock, notifications),
                actions = NotificationActions(alerts, silences, clock) { Outcome.Success("Dragon") },
                log = log,
                clock = clock,
            )
        val requests = WatchRequests(profiles, actions, WatchRefresh(alerts, publisher, queue))
    }
}
