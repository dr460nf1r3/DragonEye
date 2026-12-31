package org.dr460nf1r3.dragoneye.core.surface

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.model.Dated
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.Reading
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import java.time.Instant

internal val NOW: Instant = Instant.parse("2026-12-27T14:00:00Z")
internal val HOME = SAMPLE_PROFILE.copy(alertmanagerUid = "alertmanager")
internal val OFFICE = HOME.copy(id = ProfileId("office"), name = "Office")
internal val HOME_ALERTS = WidgetChoice.Alerts(HOME.id)
internal val HOME_CPU = WidgetChoice.Stat(HOME.id, dashboard = "nodes", panel = PanelKey("7"))
internal val HOME_CHART = WidgetChoice.Chart(HOME.id, dashboard = "nodes", panel = PanelKey("7"))
internal val CPU_CHART = StoredChart("42%")
internal val TWO_CRITICAL = AlertCounts(mapOf(AlertSeverity.CRITICAL to 2))
internal val CPU =
    StatValues("CPU", listOf(StatValue(name = "web-1", text = "82%", meaning = StatValue.Meaning.WARNING)))

/** The name and the label must never be in a surface. */
internal fun alertOf(severity: String): Alert =
    Alert(
        fingerprint = Fingerprint(severity),
        labels = mapOf("alertname" to "PaymentDown", "severity" to severity, "customer" to "acme"),
        annotations = emptyMap(),
        state = AlertState.ACTIVE,
        receivers = listOf("default"),
        startedAt = NOW,
        silencedBy = emptyList(),
        generatorUrl = null,
    )

internal fun <T> readAt(
    value: T,
    at: Instant = NOW,
) = Reading(last = Dated(value, at))
