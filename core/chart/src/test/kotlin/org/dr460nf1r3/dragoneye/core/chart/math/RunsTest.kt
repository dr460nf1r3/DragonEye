package org.dr460nf1r3.dragoneye.core.chart.math

import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Gaps
import org.junit.Assert.assertEquals
import org.junit.Test

class RunsTest {
    @Test
    fun `a missing value splits an open line`() {
        assertEquals(
            listOf(listOf(1.0, 2.0), listOf(4.0)),
            runsOf(listOf(1.0, 2.0, null, 4.0), gaps = Gaps.Open),
        )
    }

    @Test
    fun `a connected line goes on over missing values`() {
        assertEquals(listOf(listOf(1.0, 4.0)), runsOf(listOf(null, 1.0, null, null, 4.0, null), gaps = Gaps.Connected))
    }

    @Test
    fun `only a gap below the limit is connected`() {
        assertEquals(
            listOf(listOf(1.0, 2.0), listOf(3.0)),
            runsOf(listOf(1.0, null, 2.0, null, null, 3.0), gaps = Gaps.ConnectedBelow(milliseconds = 21)),
        )
    }

    @Test
    fun `a value that is not a number is missing`() {
        listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY).forEach { broken ->
            assertEquals(listOf(listOf(1.0), listOf(3.0)), runsOf(listOf(1.0, broken, 3.0), gaps = Gaps.Open))
            assertEquals(listOf(listOf(1.0, 3.0)), runsOf(listOf(1.0, broken, 3.0), gaps = Gaps.Connected))
        }
    }

    @Test
    fun `a series without a value has no line`() {
        assertEquals(emptyList<List<Double>>(), runsOf(emptyList(), gaps = Gaps.Open))
        assertEquals(emptyList<List<Double>>(), runsOf(listOf(null, Double.NaN), gaps = Gaps.Connected))
    }

    @Test
    fun `samples that a regular query left out are a gap`() {
        val samples = listOf(0L, 15, 30, 90, 105).map { TimedValue(it, 1.0) }

        assertEquals(listOf(0L, 15, 30, 45, 90, 105), samples.withMissingSamples().map { it.time })
        assertEquals(null, samples.withMissingSamples()[3].value)
    }

    @Test
    fun `irregular samples have no invented gap`() {
        val samples = listOf(0L, 7, 31, 90, 105).map { TimedValue(it, 1.0) }

        assertEquals(samples, samples.withMissingSamples())
    }

    /** Grafana compares with the step of the dashboard, which can be shorter or longer than the one of the samples. */
    @Test
    fun `the dashboard can choose the longest step`() {
        val samples = listOf(0L, 7, 31, 90).map { TimedValue(it, 1.0) }

        assertEquals(
            listOf(0L, 7, 27, 31, 51, 90, 110),
            samples.withMissingSamples(end = 111, longest = 20).map { it.time },
        )
        assertEquals(samples, samples.withMissingSamples(end = 150, longest = 60))
        assertEquals(samples, samples.withMissingSamples(longest = 0))
    }

    @Test
    fun `too few samples have no invented gap`() {
        listOf(emptyList(), listOf(0L), listOf(0L, 500), listOf(5L, 5, 5)).forEach { times ->
            val samples = times.map { TimedValue(it, 1.0) }

            assertEquals(samples, samples.withMissingSamples())
        }
    }

    @Test
    fun `a series that stopped has a gap until the end`() {
        val samples = listOf(0L, 15, 30).map { TimedValue(it, 1.0) }

        assertEquals(listOf(0L, 15, 30, 45), samples.withMissingSamples(end = 90).map { it.time })
        assertEquals(samples, samples.withMissingSamples(end = 45))
    }

    private fun runsOf(
        values: List<Double?>,
        gaps: Gaps,
    ) = values
        .mapIndexed { index, value -> TimedValue(index * 10L, value) }
        .map { sample -> TimedValue(sample.time, sample.value?.let { Extent(base = 0.0, top = it) }) }
        .runs(gaps)
        .map { run -> run.map { it.top } }
}
