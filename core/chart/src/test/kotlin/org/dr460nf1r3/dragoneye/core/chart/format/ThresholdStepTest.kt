package org.dr460nf1r3.dragoneye.core.chart.format

import org.dr460nf1r3.dragoneye.core.chart.math.Bounds
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds.Mode
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds.Step
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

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

    private fun colorOf(
        value: Double,
        mode: Mode = Mode.ABSOLUTE,
        bounds: Bounds = percent,
    ) = Thresholds(mode, steps).activeStep(value, share = (value - bounds.min) / (bounds.max - bounds.min))?.color
}
