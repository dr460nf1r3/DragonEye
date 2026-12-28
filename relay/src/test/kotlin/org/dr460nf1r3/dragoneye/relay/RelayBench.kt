package org.dr460nf1r3.dragoneye.relay

import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import org.dr460nf1r3.dragoneye.core.health.RelayStatus
import org.dr460nf1r3.dragoneye.core.notify.PushOffer
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import java.nio.file.Path

internal const val WEBHOOK_SECRET = "0123456789abcdef0123456789abcdef"
internal const val ACCESS_TOKEN = "fedcba9876543210fedcba9876543210"

/** All paths of the relay with a database in the [folder]. */
internal class RelayBench(
    folder: Path,
    limits: DeviceLimits,
    shared: String?,
) : AutoCloseable {
    private val file = folder.resolve("relay.db")
    val logger = FakeLogger()
    val clock = SettableClock()
    val store = OccurrenceStore(file)
    val devices = DeviceStore(file, limits = limits)
    private val users = UserStore(file)
    private val login = loginOf(users = users, shared = shared, logger = logger, clock = clock)

    /** The alerts that the push got. */
    val pushed = mutableListOf<List<WebhookMessage.Alert>>()

    fun start(test: ApplicationTestBuilder) {
        test.application {
            HistoryRoute(store = store, login = login, scopes = GROUPS).install(this)
            PushRoutes(
                devices = devices,
                offer = PushOffer("public"),
                ways = setOf(FakePushSender().way),
                login = login,
                clock = clock,
                logger = logger,
            ).install(this)
            val status = RelayStatus(version = "1.2.3", startedAt = NOW)
            val server =
                RelayServer(
                    store = store,
                    webhook = SharedSecret(WEBHOOK_SECRET),
                    clock = clock,
                    logger = logger,
                    onAlerts = pushed::plusAssign,
                )
            server.install(this)
            AccountRoutes(devices = devices, login = login, scopes = GROUPS) {
                status.copy(lastWebhookAt = server.lastWebhookAt)
            }.install(this)
        }
    }

    override fun close() {
        listOf(users, devices, store).forEach(AutoCloseable::close)
    }
}

/** Runs a [test] with the client of a phone. */
internal fun relayIn(
    folder: Path,
    limits: DeviceLimits = DeviceLimits(),
    shared: String? = ACCESS_TOKEN,
    test: suspend ApplicationTestBuilder.(RelayBench) -> Unit,
) = testApplication {
    RelayBench(folder, limits, shared).use { bench ->
        bench.start(this)
        test(bench)
    }
}

internal suspend fun ApplicationTestBuilder.send(
    method: HttpMethod,
    path: String,
    body: String = "",
    token: String? = ACCESS_TOKEN,
): HttpResponse =
    client.request(path) {
        this.method = method
        token?.let { header(key = HttpHeaders.Authorization, value = "Bearer $it") }
        setBody(body)
    }
