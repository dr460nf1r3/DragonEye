package org.dr460nf1r3.dragoneye.core.chart.format

import org.dr460nf1r3.dragoneye.core.chart.math.Bounds
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds.Mode
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds.Step
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Some cases are ported from packages/grafana-data/src/field/thresholds.test.ts of Grafana 13.4.0 (Apache-2.0).
 */
class ThresholdStepTest {
    private val steps = listOf(Step(null, "green"), Step(70.0, "orange"), Step(90.0, "red"))
    private val percent = Bounds(min = 0.0, max = 100.0)

    @Test
    fun `a step starts exactly at its value`() {
        val colors = listOf(-5.0, 69.9, 70.0, 89.9, 90.0, 1e9).map { colorOf(it) }

        assertEquals(listOf("green", "green", "orange", "orange", "red", "red"), colors)
    }

    @Test
    fun `a percentage is relative to the range of the field`() {
        val gigabytes = Bounds(min = 100.0, max = 300.0)

        assertEquals("green", colorOf(239.0, Mode.PERCENTAGE, gigabytes))
        assertEquals("orange", colorOf(240.0, Mode.PERCENTAGE, gigabytes))
        assertEquals(
            listOf(null, 240.0, 280.0),
            Thresholds(Mode.PERCENTAGE, steps).absoluteSteps(gigabytes).map { it.start },
        )
    }

    @Test
    fun `a value below all steps has the first one`() {
        assertEquals("orange", Thresholds(Mode.ABSOLUTE, steps.drop(1)).activeStep(5.0, share = 0.0)?.color)
        assertNull(Thresholds(Mode.ABSOLUTE, emptyList()).activeStep(5.0, share = 0.0))
    }

    @Test
    fun `the order in the dashboard does not matter`() {
        assertEquals("orange", Thresholds(Mode.ABSOLUTE, steps.reversed()).activeStep(75.0, share = 0.0)?.color)
    }

    @Test
    fun `finds the active step`() {
        val upstream = Thresholds(Mode.ABSOLUTE, listOf(Step(1.0, "ONE"), Step(10.0, "TEN"), Step(100.0, "HHH")))
        val colors =
            listOf(-1.0, 1.0, 5.0, 10.0, 11.0, 99.0, 100.0, 1000.0)
                .map { upstream.activeStep(it, share = 0.0)?.color }

        assertEquals(listOf("ONE", "ONE", "ONE", "TEN", "TEN", "TEN", "HHH", "HHH"), colors)
    }

    @Test
    fun `a percentage only looks at the share`() {
        val upstream = Thresholds(Mode.PERCENTAGE, listOf(Step(0.0, "low"), Step(50.0, "middle"), Step(75.0, "high")))

        assertEquals(
            listOf("high", "middle", "low"),
            listOf(0.9, 0.5, 0.2).map { upstream.activeStep(55.0, share = it)?.color },
        )
    }

    private fun colorOf(
        value: Double,
        mode: Mode = Mode.ABSOLUTE,
        bounds: Bounds = percent,
    ) = Thresholds(mode, steps).activeStep(value, share = (value - bounds.min) / (bounds.max - bounds.min))?.color
}
