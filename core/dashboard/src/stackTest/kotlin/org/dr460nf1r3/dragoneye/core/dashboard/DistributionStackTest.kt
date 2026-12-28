package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.transform.standard.HistogramOptions
import org.dr460nf1r3.dragoneye.core.transform.standard.buildHistogram
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The panels that show how values spread, with the answers of Prometheus and TestData. */
class DistributionStackTest {
    private val profile = TestStack.profile.copy(login = LoginMethod.ServiceAccount)

    @Test
    fun `a status history gets no more samples than it has columns`() =
        runTest {
            val states = WiredApp().statesByTitle(profile, uid = UID, width = COLUMNS)
            val doors = dataOf(states, "Doors by minute").frames

            val values = doors.map { (it.fields.last().column as Column.Numbers).values }
            assertEquals(2, values.size)
            assertTrue("${values.map { it.size }}", values.all { it.size in 10..COLUMNS + 1 })
            assertEquals(setOf(0.0, 1.0), values.flatten().toSet())
        }

    @Test
    fun `a histogram counts each value of a series one time`() =
        runTest {
            val app = WiredApp()
            val frames = dataOf(app.statesByTitle(profile, uid = UID), "Values of a sensor").frames
            val histogram = checkNotNull(buildHistogram(frames, HistogramOptions(bucketCount = 20)))

            val values = frames.flatMap { numbersOf(it.fields.last()) }
            assertTrue("${values.size}", values.size > 12)
            assertEquals(listOf(38, 40, 44, 48, 50, 52, 56, 58, 60, 64).map(Int::toDouble), numbersOf(histogram.xMin))
            assertEquals(values.size.toDouble(), numbersOf(histogram.counts.single()).sum(), 0.0)
        }

    private fun numbersOf(field: Field): List<Double> = (field.column as Column.Numbers).values.filterNotNull()

    private fun dataOf(
        states: Map<String, PanelState>,
        title: String,
    ): PanelData {
        val state = states.getValue(title)
        check(state is PanelState.Ready) { "The panel has the state $state" }
        assertEquals(emptyMap<String, String>(), state.data.errors)
        return state.data
    }

    private companion object {
        const val UID = "dragoneye-distributions"
        const val COLUMNS = 40
    }
}
