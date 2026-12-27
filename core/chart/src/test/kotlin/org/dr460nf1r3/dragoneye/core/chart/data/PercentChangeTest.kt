package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Stat.PercentChangeColor
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** How a stat shows its change. */
class PercentChangeTest {
    @Test
    fun `has three digits and the direction`() {
        assertEquals("\u2191\u00a0100%", changeOf(listOf(10.0, 20.0))?.shownText)
        assertEquals("\u2193\u00a0-33.3%", changeOf(listOf(3.0, null, 2.0))?.shownText)
        assertEquals("0%", changeOf(listOf(3.0, 9.0, 3.0))?.shownText)
    }

    @Test
    fun `a series without a first value has none`() {
        assertNull(changeOf(emptyList()))
        assertNull(changeOf(listOf(null, Double.NaN)))
        assertNull(changeOf(listOf(0.0, 5.0)))
    }

    @Test
    fun `the dashboard decides whether an increase is good`() {
        val colors = PercentChangeColor.entries

        assertEquals(
            listOf(Severity.OK, Severity.CRITICAL, null),
            colors.map { changeOf(listOf(1.0, 2.0), color = it)?.severity },
        )
        assertEquals(
            listOf(Severity.CRITICAL, Severity.OK, null),
            colors.map { changeOf(listOf(2.0, 1.0), color = it)?.severity },
        )
        assertEquals(Severity.NEUTRAL, changeOf(listOf(1.0, 1.0))?.severity)
    }

    private fun changeOf(
        values: List<Double?>,
        color: PercentChangeColor = PercentChangeColor.STANDARD,
    ) = reducedValues(fieldsOf(seriesOf("a", values)), reduceWith()).single().percentChange(color)
}
