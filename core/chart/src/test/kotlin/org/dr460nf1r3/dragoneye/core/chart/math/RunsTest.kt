package org.dr460nf1r3.dragoneye.core.chart.math

import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Gaps
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The cases with a gap mark are ported from
 * packages/grafana-data/src/transformations/transformers/nulls/nullInsertThreshold.test.ts of
 * Grafana 13.4.0 (Apache-2.0). Grafana puts a missing value at each step of a gap, and the app only at the first one.
 */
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

    @Test
    fun `a gap starts one step after the last sample`() {
        assertEquals(listOf(5L, 7, 9, 11), marked(5, 7, 11))
        assertEquals(listOf(1L, 2, 3, 4, 10), marked(1, 3, 10, longest = 1))
        assertEquals(listOf(1L, 2, 3, 4, 10, 11), marked(1, 3, 10, longest = 1, end = 13))
        assertEquals(listOf(1L, 2), marked(1, longest = 1, end = 3))
    }

    @Test
    fun `without a missing step nothing changes`() {
        assertEquals(listOf(1L), marked(1, longest = 1, end = 2))
        assertEquals(emptyList<Long>(), marked(longest = 1))
        assertEquals(listOf(1L, 2, 3), marked(1, 2, 3, longest = 1))
    }

    private fun marked(
        vararg times: Long,
        end: Long = Long.MIN_VALUE,
        longest: Long = 0,
    ) = times.map { TimedValue(it, 1.0) }.withMissingSamples(end = end, longest = longest).map { it.time }

    private fun runsOf(
        values: List<Double?>,
        gaps: Gaps,
    ) = values
        .mapIndexed { index, value -> TimedValue(index * 10L, value) }
        .map { sample -> TimedValue(sample.time, sample.value?.let { Extent(base = 0.0, top = it) }) }
        .runs(gaps)
        .map { run -> run.map { it.top } }
}
