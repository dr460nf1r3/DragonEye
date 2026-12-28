package org.dr460nf1r3.dragoneye.core.chart.format

import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DashboardColorTest {
    @Test
    fun `each name and its shades have a meaning`() {
        mapOf(
            "green" to Severity.OK,
            "semi-dark-green" to Severity.OK,
            "super-light-yellow" to Severity.WARNING,
            "orange" to Severity.WARNING,
            "dark-red" to Severity.CRITICAL,
            "blue" to Severity.INFO,
            "light-purple" to Severity.INFO,
            "gray" to Severity.NEUTRAL,
            "transparent" to Severity.NEUTRAL,
            "text" to Severity.NEUTRAL,
        ).forEach { (color, severity) -> assertEquals(color, severity, severityOf(color)) }
    }

    @Test
    fun `a colour value has the meaning of its hue`() {
        mapOf(
            "#F2495C" to Severity.CRITICAL,
            "#FF9830" to Severity.WARNING,
            "#FADE2A" to Severity.WARNING,
            "#73BF69" to Severity.OK,
            "#5794F2" to Severity.INFO,
            "#0f0" to Severity.OK,
            "#73BF6980" to Severity.OK,
            "rgb(242, 73, 92)" to Severity.CRITICAL,
            "rgba(50, 172, 45, 0.97)" to Severity.OK,
            "#808080" to Severity.NEUTRAL,
        ).forEach { (color, severity) -> assertEquals(color, severity, severityOf(color)) }
    }

    @Test
    fun `an unknown text has no hue`() {
        listOf("", "#12", "#zzzzzz", "rgb(1)", "rgb(999, 0, 0)", "rgb(\u0663, 0, 0)", "chartreuse-ish", "-").forEach {
            assertNull(it, hueOf(it))
        }
    }
}
