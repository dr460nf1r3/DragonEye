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

fun main() {
    val status = RelayStatus(version = relayVersion(), startedAt = CLOCK.instant())
    val settings = RelaySettings.parse(System.getenv())
    val secrets = RelaySecrets.read(settings)
    val fcm = settings.fcm?.let(FcmProject::read)
    OccurrenceStore(settings.database).use { store ->
        DeviceStore(settings.database, limit = settings.maxDevices).use { devices ->
            val key = devices.signingKey
            embeddedServer(CIO, host = settings.host, port = settings.port) {
                val logger = RelayLogger(log)
                val tasks = RelayTasks(logger)
                val fanOut = startPush(devices = devices, key = key, secrets = secrets, fcm = fcm, logger = logger)
                RelayServer(
                    store = store,
                    secrets = secrets,
                    clock = CLOCK,
                    logger = logger,
                    status = { status.copy(devices = devices.count(), failingTasks = tasks.failing) },
                    onAlerts = fanOut::send,
                ).install(this)
                launch { compare(store = store, settings = settings, tasks = tasks, logger = logger) }
                launch { cleanUp(store = store, devices = devices, settings = settings, tasks = tasks) }
            }.start(wait = true)
        }
    }
}

internal fun Application.startPush(
    devices: DeviceStore,
    key: SigningKey,
    secrets: RelaySecrets,
    fcm: FcmProject?,
    logger: Logger,
): AlertFanOut {
    val senders =
        listOfNotNull(
            UnifiedPushSender(key, CLOCK),
            fcm?.let { FcmSender(account = it.account, clock = CLOCK, logger = logger) },
        )
    PushRoutes(
        devices = devices,
        offer = PushOffer(vapidKey = key.publicKey, fcm = fcm?.app),
        ways = senders.map(PushSender::way).toSet(),
        secrets = secrets,
        clock = CLOCK,
        logger = logger,
    ).install(this)
    return AlertFanOut(devices = devices, senders = senders, scope = this, logger = logger)
}

private suspend fun compare(
    store: OccurrenceStore,
    settings: RelaySettings,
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
    settings: RelaySettings,
    tasks: RelayTasks,
) {
    tasks.repeat(name = "cleanup", pause = 1.hours) {
        store.deleteBefore(CLOCK.instant() - settings.retention)
        devices.deleteBefore(CLOCK.instant() - DEVICE_LIFE)
    }
}
