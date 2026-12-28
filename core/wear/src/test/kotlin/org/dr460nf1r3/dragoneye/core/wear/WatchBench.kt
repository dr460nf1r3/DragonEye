package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.alerts.ObservedAlertSource
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.notify.NotificationActions
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppLockSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeClock
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRefreshQueue
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSilenceControl
import org.dr460nf1r3.dragoneye.testing.fakes.FakeWatchOutlet
import java.time.Duration

/** The phone side of this module, wired as the app wires it. */
internal class WatchBench(
    vararg profiles: Profile = arrayOf(HOME, WORK),
) {
    private val clock = FakeClock(NOW)
    val server = FakeAlertSource()
    val silences = FakeSilenceControl()
    val outlet = FakeWatchOutlet()
    val profiles = FakeProfileStore(*profiles)
    val lock = FakeAppLockSettings()
    val notifications = FakeNotificationStore()
    val queue = FakeRefreshQueue()

    /** Runs before each answer of the server. */
    var whileReading: suspend () -> Unit = {}
    private val slowServer =
        object : AlertSource by server {
            override suspend fun alerts(profile: Profile): Outcome<List<Alert>> {
                whileReading()
                return server.alerts(profile)
            }
        }
    private val sources = WatchSources(this.profiles, lock)
    private val publisher = WatchPublisher(outlet, sources, clock)
    val alerts = ObservedAlertSource(slowServer, setOf(publisher))
    private val follower = WatchFollower(sources, publisher, alerts)
    private val actions =
        WatchActions(
            profiles = this.profiles,
            permission = WatchPermission(lock, notifications),
            actions = NotificationActions(alerts, silences, clock) { Outcome.Success("Dragon") },
            clock = clock,
        )
    private val requests = WatchRequests(this.profiles, actions, WatchRefresh(alerts, publisher, queue))

    suspend fun item(profile: Profile = HOME): WatchAlerts? = outlet.items()[profile.id]

    suspend fun details(profile: Profile = HOME): WatchContent.Details? = item(profile)?.run { content?.details }

    fun follow(scope: CoroutineScope) {
        scope.launch { follower.follow() }
    }

    /** Returns after the whole work, also the part that comes after the answer. */
    suspend fun send(request: WatchRequest): PhoneReply = send(request.toBytes())

    suspend fun send(bytes: ByteArray): PhoneReply = buildList { answer(bytes, ::add) }.single()

    /** The [reply] gets the answer as soon as the watch does. */
    suspend fun answer(
        bytes: ByteArray,
        reply: (PhoneReply) -> Unit,
    ) = requests.answer(bytes) { reply(PhoneReply.from(it)) }

    fun pass(duration: Duration) {
        clock.pass(duration)
    }
}
