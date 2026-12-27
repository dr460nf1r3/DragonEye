package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds.Mode
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds.Step
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.junit.Assert.assertEquals
import org.junit.Test

/** The band with the thresholds as the documentation of the gauge describes it. */
class GaugeRangeTest {
    private val steps = listOf(Step(null, "green"), Step(100.0, "yellow"), Step(180.0, "red"))

    @Test
    fun `each threshold is a part of the range with its value at the start`() {
        val expected =
            listOf(
                GaugeRange(start = 0f, end = 0.5f, severity = Severity.OK, label = null),
                GaugeRange(start = 0.5f, end = 0.9f, severity = Severity.WARNING, label = "100 ms"),
                GaugeRange(start = 0.9f, end = 1f, severity = Severity.CRITICAL, label = "180 ms"),
            )

        assertEquals(expected, rangesOf(min = 0.0, max = 200.0))
    }

    @Test
    fun `a threshold outside the range has no part`() {
        assertEquals(listOf(Severity.OK), rangesOf(min = 0.0, max = 50.0).map { it.severity })
        assertEquals(
            listOf(Severity.CRITICAL to null),
            rangesOf(min = 180.0, max = 200.0).map { it.severity to it.label },
        )
    }

    @Test
    fun `a percentage has its own label`() {
        val percent = listOf(Step(null, "green"), Step(75.0, "red"))

        assertEquals(
            listOf(0f to null, 0.75f to "75%"),
            rangesOf(min = 100.0, max = 300.0, mode = Mode.PERCENTAGE, steps = percent).map { it.start to it.label },
        )
    }

    private fun rangesOf(
        min: Double,
        max: Double,
        mode: Mode = Mode.ABSOLUTE,
        steps: List<Step> = this.steps,
    ): List<GaugeRange> {
        val options = FieldOptions(unit = "ms", min = min, max = max, thresholds = Thresholds(mode, steps))
        return fieldsOf(seriesOf("a", listOf(1.0)), panel = panelOf(options = options)).last().gaugeRanges()
    }
}
