package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeClock
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeWatchOutlet
import org.dr460nf1r3.dragoneye.testing.fakes.PhoneOfWatch
import java.time.Duration

/** The phone side of this module with a server that can be slow. */
internal class WatchBench(
    vararg profiles: Profile = arrayOf(HOME, WORK),
) {
    private val clock = FakeClock(NOW)
    val server = FakeAlertSource()
    val outlet = FakeWatchOutlet()
    val profiles = FakeProfileStore(*profiles)

    /** Runs before each answer of the server. */
    var whileReading: suspend () -> Unit = {}
    private val slowServer =
        object : AlertSource by server {
            override suspend fun alerts(profile: Profile): Outcome<List<Alert>> {
                whileReading()
                return server.alerts(profile)
            }
        }
    private val phone = PhoneOfWatch(profiles = this.profiles, outlet = outlet, server = slowServer, clock = clock)
    val lock get() = phone.lock
    val notifications get() = phone.notifications
    val silences get() = phone.silences
    val queue get() = phone.queue
    val alerts get() = phone.alerts
    val logins get() = phone.logins
    val items get() = phone.items
    val log get() = phone.log
    val debts get() = phone.debts

    suspend fun item(profile: Profile = HOME): WatchAlerts? = outlet.items()?.get(profile.id)

    suspend fun written(): Set<ProfileId> = outlet.items().orEmpty().keys

    suspend fun details(profile: Profile = HOME): WatchContent.Details? = item(profile)?.run { content?.details }

    fun follow(scope: CoroutineScope) {
        scope.launch { phone.follower.follow() }
    }

    /** Returns after the whole work, also the part that comes after the answer. */
    suspend fun send(request: WatchRequest): PhoneReply = send(request.toBytes())

    suspend fun send(bytes: ByteArray): PhoneReply = buildList { answer(bytes, ::add) }.single()

    /** The [reply] gets the answer as soon as the watch does. */
    suspend fun answer(
        bytes: ByteArray,
        reply: (PhoneReply) -> Unit,
    ) = phone.requests.answer(bytes) { reply(PhoneReply.from(it)) }

    /** The process of the phone ends and starts again. */
    fun restart() {
        phone.restart()
    }

    fun pass(duration: Duration) {
        clock.pass(duration)
    }
}
