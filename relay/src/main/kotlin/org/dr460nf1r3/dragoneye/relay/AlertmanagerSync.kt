package org.dr460nf1r3.dragoneye.relay

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.model.Logger
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse.BodyHandlers
import java.time.Clock
import java.time.DateTimeException
import java.time.Duration

/**
 * Compares the history with the alerts of Alertmanager, which sends no notification for a silenced alert. After a
 * restart Alertmanager has no alerts for a short time. Their entries end then, and open again in a later comparison.
 */
class AlertmanagerSync(
    address: URI,
    private val store: OccurrenceStore,
    private val clock: Clock,
    private val logger: Logger,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val client = HttpClient.newBuilder().connectTimeout(TIMEOUT).build()
    private val request =
        HttpRequest
            .newBuilder(URI("${address.toString().trimEnd('/')}/api/v2/alerts"))
            .timeout(TIMEOUT)
            .build()
    private var isAvailable = true

    suspend fun run() {
        val askedAt = clock.instant()
        val firing = firingAlerts()
        if (firing != null) {
            store.sync(firing.map { it.toAlert() }, askedAt)
        }
        report(isAvailable = firing != null)
    }

    private suspend fun firingAlerts(): List<FiringAlert>? =
        try {
            val answer = runInterruptible(dispatcher) { client.send(request, BodyHandlers.ofString()) }
            answer.takeIf { it.statusCode() == HttpURLConnection.HTTP_OK }?.let { JSON.decodeFromString(it.body()) }
        } catch (_: IOException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        } catch (_: DateTimeException) {
            null
        }

    private fun report(isAvailable: Boolean) {
        if (isAvailable != this.isAvailable) {
            this.isAvailable = isAvailable
            if (isAvailable) {
                logger.info("Alertmanager gives its alerts again")
            } else {
                logger.warn("Alertmanager does not give its alerts, so the end of a silenced alert is unknown")
            }
        }
    }

    private companion object {
        val TIMEOUT: Duration = Duration.ofSeconds(10)
        val JSON = Json { ignoreUnknownKeys = true }
    }
}
