package org.dr460nf1r3.dragoneye.relay

import io.ktor.server.application.Application
import io.ktor.server.application.log
import io.ktor.server.cio.CIO
import io.ktor.server.engine.embeddedServer
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.health.RelayStatus
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.notify.PushOffer
import java.time.Clock
import java.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds

private val CLOCK = Clock.systemUTC()
private val DEVICE_LIFE = Duration.ofDays(30)

/** Reads all files of the operator at its start, so an error in one of them ends it before it answers a request. */
internal class RelayService(
    private val settings: RelaySettings,
) {
    private val database = settings.users.database
    private val secrets = RelaySecrets.read(settings)
    private val scopes = UserScopes.read(settings.users.groupsFile)
    private val fcm = settings.fcm?.let(FcmProject::read)
    private val status = RelayStatus(version = relayVersion(), startedAt = CLOCK.instant())

    /** Returns after the end of the service. */
    fun run() {
        OccurrenceStore(database).use { store ->
            DeviceStore(database, limits = settings.users.devices).use { devices ->
                UserStore(database).use { users -> serve(store = store, devices = devices, users = users) }
            }
        }
    }

    private fun serve(
        store: OccurrenceStore,
        devices: DeviceStore,
        users: UserStore,
    ) {
        embeddedServer(CIO, host = settings.host, port = settings.port) {
            val logger = RelayLogger(log)
            val tasks = RelayTasks(logger)
            val login = UserLogin(users = users, shared = secrets.access, clock = CLOCK, logger = logger)
            launch { checkUsers(users = users, scopes = scopes, logins = secrets.logins, logger = logger) }
            val fanOut =
                AlertFanOut(
                    devices = devices,
                    senders = startPush(devices = devices, login = login, fcm = fcm, logger = logger),
                    background = this,
                    logger = logger,
                    scopes = scopes,
                    logins = secrets.logins,
                )
            HistoryRoute(store = store, login = login, scopes = scopes).install(this)
            val server =
                RelayServer(
                    store = store,
                    webhook = secrets.webhook,
                    clock = CLOCK,
                    logger = logger,
                    onAlerts = fanOut::send,
                )
            server.install(this)
            AccountRoutes(devices = devices, login = login, scopes = scopes) {
                status.copy(lastWebhookAt = server.lastWebhookAt, failingTasks = tasks.failing)
            }.install(this)
            launch { compare(store = store, tasks = tasks, logger = logger) }
            launch { cleanUp(store = store, devices = devices, tasks = tasks) }
        }.start(wait = true)
    }

    private suspend fun compare(
        store: OccurrenceStore,
        tasks: RelayTasks,
        logger: Logger,
    ) {
        settings.alertmanager?.let { address ->
            val sync = AlertmanagerSync(address = address, store = store, clock = CLOCK, logger = logger)
            tasks.repeat(name = "comparison", pause = 15.seconds, work = sync::run)
        }
    }

    private suspend fun cleanUp(
        store: OccurrenceStore,
        devices: DeviceStore,
        tasks: RelayTasks,
    ) {
        tasks.repeat(name = "cleanup", pause = 1.hours) {
            store.deleteBefore(CLOCK.instant() - settings.retention)
            devices.deleteBefore(CLOCK.instant() - DEVICE_LIFE)
        }
    }
}

/** Opens the paths of the push and gives a sender for each push service that the relay can reach. */
internal fun Application.startPush(
    devices: DeviceStore,
    login: UserLogin,
    fcm: FcmProject?,
    logger: Logger,
): List<PushSender> {
    val senders =
        listOfNotNull(
            UnifiedPushSender(devices.signingKey, CLOCK),
            fcm?.let { FcmSender(account = it.account, clock = CLOCK, logger = logger) },
        )
    PushRoutes(
        devices = devices,
        offer = PushOffer(vapidKey = devices.signingKey.publicKey, fcm = fcm?.app),
        ways = senders.map(PushSender::way).toSet(),
        login = login,
        clock = CLOCK,
        logger = logger,
    ).install(this)
    return senders
}
