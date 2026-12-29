package org.dr460nf1r3.dragoneye.core.transform.feature

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.fieldOf
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.dr460nf1r3.dragoneye.core.transform.times
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Ported from public/app/plugins/panel/heatmap/fields.test.ts of Grafana 13.4.0 (AGPL-3.0-only). */
class BucketRowsTest {
    @Test
    fun `outer joins multiple frames, with the lowest number first`() {
        val rows = bucketRowsOf(listOf(series("10", 1000L to 30.0, 3000L to 40.0), series("2", 1000L to 10.0)))

        assertEquals(listOf("2", "10"), rows?.names())
        assertEquals(listOf(listOf(10.0, null), listOf(30.0, 40.0)), rows?.values())
    }

    @Test
    fun `outer joins multiple frames without sorting when the names are not numbers`() {
        assertEquals(
            listOf("memory", "cpu"),
            bucketRowsOf(listOf(series("memory", 1000L to 10.0), series("cpu", 1000L to 30.0)))?.names(),
        )
    }

    @Test
    fun `uses a single frame as it is when one of its names is not a number`() {
        val frame = frameOf(times("time", 1000), numbers("2", 5.0), numbers("other", 10.0), numbers("1", 15.0))

        assertEquals(listOf("2", "other", "1"), bucketRowsOf(listOf(frame))?.names())
    }

    @Test
    fun `sorts and reorders the number fields when their names are numbers`() {
        val frame = frameOf(times("time", 1000), numbers("+Inf", 1.0), numbers("10 ms", 5.0), numbers("2 ms", 15.0))

        val rows = bucketRowsOf(listOf(frame))

        assertEquals(listOf("2 ms", "10 ms", "+Inf"), rows?.names())
        assertEquals(listOf(listOf(15.0), listOf(5.0), listOf(1.0)), rows?.values())
    }

    @Test
    fun `the time comes first, and a text is not a bucket`() {
        val frame = frameOf(numbers("1", 5.0), texts("host", "a"), times("time", 1000))

        assertEquals(listOf("time", "1"), bucketRowsOf(listOf(frame))?.run { fields.map { it.name } })
    }

    @Test
    fun `without a time or a number there are no rows`() {
        assertNull(bucketRowsOf(listOf(frameOf(numbers("1", 5.0)))))
        assertNull(bucketRowsOf(listOf(frameOf(times("time", 1000)))))
        assertNull(bucketRowsOf(emptyList()))
    }

    private fun series(
        name: String,
        vararg samples: Pair<Long, Double>,
    ): Frame =
        frameOf(
            fieldOf("time", Column.Times(samples.map { it.first })),
            fieldOf(name, Column.Numbers(samples.map { it.second })),
        )

    private fun Frame.names() = fields.drop(1).map { it.displayName }

    private fun Frame.values() = fields.drop(1).map { (it.column as Column.Numbers).values }
}
