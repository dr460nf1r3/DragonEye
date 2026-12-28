package org.dr460nf1r3.dragoneye.core.query.rule

import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent.Order
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent.State
import org.junit.Assert.assertEquals
import org.junit.Test

private val EVERY_STATE = State.entries.toSet()

/** Ported from public/app/plugins/panel/alertlist/util.test.tsx of Grafana 13.4.0 (AGPL-3.0-only). */
class AlertSelectionTest {
    private val rules = listOf(TARGET_DOWN, recordingRule("job:up:sum"), QUIET, DISK_FULL)

    @Test
    fun `shows the rules of the chosen states`() {
        assertEquals(listOf("diskFull", "TargetDown"), names(AlertListContent()))
        assertEquals(listOf("TargetDown"), names(AlertListContent(states = setOf(State.FIRING))))
        assertEquals(emptyList<String>(), names(AlertListContent(states = setOf(State.INACTIVE))))
    }

    @Test
    fun `a rule without alerts needs an option of its own and no filter for labels`() {
        val all = AlertListContent(states = EVERY_STATE, hasQuietRules = true)

        assertEquals(listOf("diskFull", "Quiet", "TargetDown"), names(all))
        assertEquals(listOf("diskFull", "TargetDown"), names(all.copy(states = AlertListContent().states)))
        assertEquals(listOf("TargetDown"), names(all.copy(matchers = "severity=critical")))
    }

    @Test
    fun `filters by a part of the name and by the dashboard of the annotation`() {
        assertEquals(listOf("diskFull"), names(AlertListContent(name = "DISK")))
        assertEquals(listOf("diskFull"), names(AlertListContent(isOfDashboard = true)))
    }

    @Test
    fun `a rule stays if the filter accepts one of its alerts`() {
        val content = AlertListContent(states = setOf(State.FIRING), matchers = """{job="caddy"}""")

        assertEquals(emptyList<String>(), names(content))
        assertEquals(listOf("TargetDown"), names(content.copy(matchers = "{job=~\"no.*\"}")))
    }

    @Test
    fun `filters the alerts by state and by label`() {
        val alerts =
            listOf(
                activeAlert(Rule.State.PENDING, minutes = 1, "severity" to "critical"),
                activeAlert(Rule.State.FIRING, minutes = 1, "severity" to "low"),
                activeAlert(Rule.State.FIRING, minutes = 1, "region" to "asia"),
                activeAlert(Rule.State.INACTIVE, minutes = null),
            )

        fun accepted(content: AlertListContent) = alerts.filter(AlertSelection(content)::accepts)

        assertEquals(4, accepted(AlertListContent(states = EVERY_STATE)).size)
        assertEquals(alerts.take(3), accepted(AlertListContent()))
        assertEquals(alerts.take(1), accepted(AlertListContent(states = setOf(State.PENDING))))
        assertEquals(alerts.slice(1..1), accepted(AlertListContent(states = EVERY_STATE, matchers = "{severity=low}")))
        val both = AlertListContent(states = setOf(State.PENDING), matchers = "{severity=low}")
        assertEquals(emptyList<Rule.ActiveAlert>(), accepted(both))
    }

    @Test
    fun `sorts the rules by name, state and time`() {
        fun inOrder(order: Order) =
            names(AlertListContent(order = order, states = EVERY_STATE, hasQuietRules = true)).joinToString(" ")

        assertEquals("diskFull Quiet TargetDown", inOrder(Order.NAME))
        assertEquals("TargetDown Quiet diskFull", inOrder(Order.NAME_REVERSED))
        assertEquals("TargetDown diskFull Quiet", inOrder(Order.IMPORTANCE))
        assertEquals("diskFull TargetDown Quiet", inOrder(Order.OLDEST))
        assertEquals("Quiet TargetDown diskFull", inOrder(Order.NEWEST))
    }

    @Test
    fun `equal alerts have the order of their labels`() {
        val alerts = listOf("b", "a", "c").map { activeAlert(Rule.State.FIRING, minutes = 1, "host" to it) }
        val sorted = AlertSelection(AlertListContent(order = Order.IMPORTANCE)).alertsOf(alerts)

        assertEquals(listOf("a", "b", "c"), sorted.map { it.labels["host"] })
    }

    @Test
    fun `reads matchers with and without braces and quotes`() {
        assertEquals(listOf("a=\"1\"", "b!~\"x,y\""), matchersIn("""{ a=1, b!~"x,y" }""").map { "$it" })
        assertEquals(listOf("a=\"1\""), matchersIn("a=1").map { "$it" })
        assertEquals(emptyList<Any>(), matchersIn("  "))
        assertEquals(emptyList<Any>(), matchersIn("a=1, broken"))
    }

    private fun names(content: AlertListContent) =
        AlertSelection(content).rulesOf(rules, dashboard = "node").map { it.name }
}
