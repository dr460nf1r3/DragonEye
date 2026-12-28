package org.dr460nf1r3.dragoneye.relay

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import java.nio.file.Path

/** Gives the milliseconds of virtual time until the last delivery ended. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun fanOutIn(
    folder: Path,
    senders: List<PushSender>,
    logger: FakeLogger = FakeLogger(),
    logins: Set<RelayUser.Login> = EACH_LOGIN,
    test: suspend FanOutScene.(DeviceStore) -> Unit,
): Long {
    var time = 0L
    runTest {
        DeviceStore(folder.resolve("relay.db"), StandardTestDispatcher(testScheduler)).use { devices ->
            val fanOut =
                AlertFanOut(
                    devices = devices,
                    senders = senders,
                    background = this,
                    logger = logger,
                    scopes = GROUPS,
                    logins = logins,
                )
            FanOutScene(folder, this, fanOut).test(devices)
            testScheduler.advanceUntilIdle()
            time = currentTime
        }
    }
    return time
}

internal class FanOutScene(
    private val folder: Path,
    scope: TestScope,
    private val fanOut: AlertFanOut,
) {
    val testScheduler = scope.testScheduler

    fun send(alerts: List<WebhookMessage.Alert>) {
        fanOut.send(alerts)
    }

    suspend fun userOf(group: String): RelayUser =
        operator {
            newUser("anna", UserLimits(groups = listOf(group)))
            named("anna")
        }

    suspend fun remove(name: String) {
        operator { remove(name) }
    }

    suspend fun limit(
        name: String,
        limits: UserLimits,
    ) {
        operator { changeLimits(name) { limits } }
    }

    private suspend fun <T> operator(work: suspend UserStore.() -> T): T =
        asOperator(folder, StandardTestDispatcher(testScheduler), work)
}

/** An alert with the team and the severity in its [name], for example `db-critical`. */
internal fun teamAlert(name: String): WebhookMessage.Alert {
    val (team, severity) = name.split("-")
    return firing(name, minutesAgo = 1).copy(labels = mapOf("team" to team, "severity" to severity))
}
