package org.dr460nf1r3.dragoneye.relay

import io.ktor.server.application.log
import io.ktor.server.cio.CIO
import io.ktor.server.engine.embeddedServer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds

fun main() {
    val settings = RelaySettings.parse(System.getenv())
    val clock = Clock.systemUTC()
    val secrets = RelaySecrets.read(settings)
    OccurrenceStore(settings.database).use { store ->
        embeddedServer(CIO, host = settings.host, port = settings.port) {
            val logger = RelayLogger(log)
            RelayServer(store = store, secrets = secrets, clock = clock, logger = logger).install(this)
            settings.alertmanager?.let { address ->
                val sync = AlertmanagerSync(address = address, store = store, clock = clock, logger = logger)
                launch {
                    while (true) {
                        sync.run()
                        delay(15.seconds)
                    }
                }
            }
            launch {
                while (true) {
                    store.deleteBefore(clock.instant() - settings.retention)
                    delay(1.hours)
                }
            }
        }.start(wait = true)
    }
}
