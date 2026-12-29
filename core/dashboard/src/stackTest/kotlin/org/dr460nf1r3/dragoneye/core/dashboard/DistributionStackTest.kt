package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.transform.feature.HeatmapAxis
import org.dr460nf1r3.dragoneye.core.transform.feature.HeatmapBuckets
import org.dr460nf1r3.dragoneye.core.transform.feature.calculateHeatmapFromData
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
            val states = WiredApp().run { statesByTitle(profile, openWithToken(profile, UID), COLUMNS) }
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
            val frames =
                dataOf(app.statesByTitle(profile, app.openWithToken(profile, UID)), "Values of a sensor").frames
            val histogram = checkNotNull(buildHistogram(frames, HistogramOptions(bucketCount = 20)))

            val values = frames.flatMap { numbersOf(it.fields.last()) }
            assertTrue("${values.size}", values.size > 12)
            assertEquals(listOf(38, 40, 44, 48, 50, 52, 56, 58, 60, 64).map(Int::toDouble), numbersOf(histogram.xMin))
            assertEquals(values.size.toDouble(), numbersOf(histogram.counts.single()).sum(), 0.0)
        }

    @Test
    fun `the classic and the native buckets of one metric count the same requests`() =
        runTest {
            val states = WiredApp().run { statesByTitle(profile, openWithToken(profile, UID)) }
            val classic = dataOf(states, "Classic buckets").frames.single()
            val native = dataOf(states, "Native histogram").frames.single()

            assertEquals(Frame.Type.HEATMAP_ROWS to Frame.Type.HEATMAP_CELLS, classic.type to native.type)
            assertTrue(native.fields.map { it.name }.containsAll(listOf("yMin", "yMax", "count")))
            val expected = rowTotals(classic)
            val totals = cellTotals(native)
            assertTrue("$totals", totals.isNotEmpty() && expected.keys.containsAll(totals.keys))
            totals.forEach { (time, total) -> assertEquals(expected.getValue(time), total, 0.01) }
        }

    @Test
    fun `a heatmap counts the values of a query`() =
        runTest {
            val frames =
                dataOf(WiredApp().run { statesByTitle(profile, openWithToken(profile, UID)) }, "Calculated from series")
                    .frames
            val buckets = HeatmapBuckets(yBuckets = HeatmapAxis(mode = HeatmapAxis.Mode.COUNT, value = "10"))
            val heatmap = calculateHeatmapFromData(frames, buckets, window = null) as Outcome.Success

            val values = frames.flatMap { frame -> frame.fields.drop(1).flatMap(::numbersOf) }
            assertTrue("${values.size}", values.size > 20)
            assertEquals(values.size.toDouble(), numbersOf(heatmap.value.fields.last()).sum(), 0.0)
        }

    private fun rowTotals(frame: Frame): Map<Long, Double> {
        val buckets = frame.fields.drop(1).map { (it.column as Column.Numbers).values }
        val sums = timesOf(frame).mapIndexed { row, time -> time to buckets.sumOf { it[row] ?: 0.0 } }
        return sums.filter { (_, sum) -> sum > 0 }.toMap()
    }

    private fun cellTotals(frame: Frame): Map<Long, Double> =
        timesOf(frame)
            .zip(numbersOf(frame.fields.first { it.name == "count" }))
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, counts) -> counts.sum() }
            .filterValues { it > 0 }

    private fun timesOf(frame: Frame): List<Long> =
        (frame.fields.first().column as Column.Times).epochMilliseconds.filterNotNull()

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
