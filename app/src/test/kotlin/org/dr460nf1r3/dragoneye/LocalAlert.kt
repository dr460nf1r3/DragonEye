package org.dr460nf1r3.dragoneye

import mockwebserver3.MockResponse
import org.dr460nf1r3.dragoneye.core.model.Profile
import java.time.Clock
import java.time.Duration
import java.time.Instant

/** One alert of an Alertmanager. Two profiles can have the same [name], and only the [summary] tells them apart. */
internal data class LocalAlert(
    val name: String,
    val summary: String,
    val severity: String = "critical",
    val instance: String = "web-1:9100",
)

/**
 * A profile whose Alertmanager fires the [alerts]. Each data source has the [name] in its ID, because the data
 * sources of all profiles are in the same Grafana.
 */
internal fun LocalGrafana.profileWith(
    name: String,
    alerts: List<LocalAlert>,
    clock: Clock = Clock.systemUTC(),
): Profile {
    val source = "alertmanager-$name"
    val api = "/api/datasources/proxy/uid/$source/api/v2"
    answer("$api/alerts") {
        MockResponse(body = alerts.joinToString(prefix = "[", postfix = "]") { it.json(clock.instant()) })
    }
    answer("$api/silences") { MockResponse(body = "[]") }
    return profile(name).copy(alertmanagerUid = source, prometheusUid = "prometheus-$name", lokiUid = "loki-$name")
}

private fun LocalAlert.json(now: Instant): String {
    val start = now - Duration.ofMinutes(12)
    return """
        {"annotations":{"summary":"$summary"},"startsAt":"$start","updatedAt":"$now",
        "endsAt":"${now + Duration.ofMinutes(5)}","fingerprint":"$name-$instance","receivers":[{"name":"default"}],
        "status":{"inhibitedBy":[],"mutedBy":[],"silencedBy":[],"state":"active"},"generatorURL":"",
        "labels":{"alertname":"$name","instance":"$instance","job":"node","severity":"$severity"}}
        """.trimIndent()
}
