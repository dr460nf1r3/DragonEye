package org.dr460nf1r3.dragoneye.core.query.rule

import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertItems.Row
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertItems.Section
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent.State
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent.View
import org.dr460nf1r3.dragoneye.testing.fakes.cpuTimeOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.seconds

/**
 * Ported from public/app/plugins/panel/alertlist/unified-alerting/GroupedView.test.tsx of Grafana 13.4.0
 * (AGPL-3.0-only).
 */
class AlertSectionsTest {
    private val rules = listOf(TARGET_DOWN, DISK_FULL)

    @Test
    fun `a rule has its oldest start and the numbers of its alerts`() {
        val content = AlertListContent(states = setOf(State.FIRING))

        val row =
            Row(
                name = "TargetDown",
                state = State.FIRING,
                since = NOON.minusSeconds(300),
                labels = mapOf("severity" to "critical"),
                alerts = AlertItems.Alerts(shown = 1, hidden = 1),
            )
        assertEquals(listOf(Section(labels = null, rows = listOf(row))), sectionsOf(listOf(TARGET_DOWN), content))
    }

    @Test
    fun `the limit counts rules and not alerts`() {
        val content = AlertListContent(view = View.RULES_AND_ALERTS, limit = 1)

        val rows = sectionsOf(rules, content).single().rows

        assertEquals(
            listOf(null, "caddy", "node"),
            rows.map { row -> row.labels["job"] },
        )
        assertEquals(listOf(true, false, false), rows.map { it.alerts != null })
    }

    @Test
    fun `a number has no rows`() {
        assertEquals(emptyList<Section>(), sectionsOf(rules, AlertListContent(view = View.NUMBER)))
    }

    @Test
    fun `groups the alerts by labels, and the rules without one of them come last`() {
        val jobs =
            alertingRule("Jobs", Rule.State.FIRING).copy(
                alerts =
                    listOf(
                        activeAlert(Rule.State.FIRING, minutes = 1, "job" to "job-1", "severity" to "high"),
                        activeAlert(Rule.State.FIRING, minutes = 1, "job" to "job-2", "severity" to "low"),
                    ),
            )
        val other =
            alertingRule("Other", Rule.State.FIRING).copy(
                alerts = listOf(activeAlert(Rule.State.FIRING, minutes = 1, "foo" to "bar", "severity" to "low")),
            )
        val content = AlertListContent(view = View.GROUPS, groups = listOf("job", "severity"), limit = 0)

        assertEquals(
            listOf(mapOf("job" to "job-1", "severity" to "high"), mapOf("job" to "job-2", "severity" to "low"), null),
            sectionsOf(listOf(other, jobs), content).map { it.labels },
        )
    }

    @Test
    fun `a group without an accepted alert is left out`() {
        val content = AlertListContent(view = View.GROUPS, groups = listOf("job"), states = setOf(State.FIRING))

        assertEquals(listOf(mapOf("job" to "node")), sectionsOf(listOf(TARGET_DOWN), content).map { it.labels })
    }

    @Test
    fun `ten thousand alerts are in their groups within a second`() {
        val alerts =
            List(10_000) { index ->
                activeAlert(Rule.State.FIRING, minutes = index % 60L, "host" to "$index", "job" to "${index % 100}")
            }
        val many =
            List(10) { alertingRule("Rule $it", Rule.State.FIRING).copy(alerts = alerts.drop(it * 1_000).take(1_000)) }
        val content = AlertListContent(view = View.GROUPS, groups = listOf("job"), matchers = "host=~\".+\"")

        val time =
            cpuTimeOf {
                assertEquals(100, sectionsOf(AlertSelection(content).rulesOf(many, dashboard = ""), content).size)
            }

        assertTrue("$time", time < 1.seconds)
    }
}
