package org.dr460nf1r3.dragoneye.relay

import io.ktor.server.application.Application
import io.ktor.server.application.log
import io.ktor.server.cio.CIO
import io.ktor.server.engine.embeddedServer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.health.RelayStatus
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.notify.PushOffer
import java.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds

private val CLOCK = Clock.systemUTC()

fun main() {
    val status = RelayStatus(version = relayVersion(), startedAt = CLOCK.instant())
    val settings = RelaySettings.parse(System.getenv())
    val secrets = RelaySecrets.read(settings)
    val fcm = settings.fcm?.let(FcmProject::read)
    OccurrenceStore(settings.database).use { store ->
        DeviceStore(settings.database).use { devices ->
            val key = devices.signingKey
            embeddedServer(CIO, host = settings.host, port = settings.port) {
                val logger = RelayLogger(log)
                val fanOut = startPush(devices = devices, key = key, secrets = secrets, fcm = fcm, logger = logger)
                RelayServer(
                    store = store,
                    secrets = secrets,
                    clock = CLOCK,
                    logger = logger,
                    status = { status.copy(devices = devices.count()) },
                    onAlerts = fanOut::send,
                ).install(this)
                keepHistory(store, settings, logger)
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

private fun Application.keepHistory(
    store: OccurrenceStore,
    settings: RelaySettings,
    logger: Logger,
) {
    settings.alertmanager?.let { address ->
        val sync = AlertmanagerSync(address = address, store = store, clock = CLOCK, logger = logger)
        launch {
            while (true) {
                sync.run()
                delay(15.seconds)
            }
        }
    }
    launch {
        while (true) {
            store.deleteBefore(CLOCK.instant() - settings.retention)
            delay(1.hours)
        }
    }
}
