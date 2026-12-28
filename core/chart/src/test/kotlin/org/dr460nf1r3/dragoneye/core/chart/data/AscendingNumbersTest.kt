package org.dr460nf1r3.dragoneye.core.chart.data

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Ported from packages/grafana-data/src/transformations/transformers/joinDataFrames.test.ts of Grafana 13.4.0
 * (Apache-2.0).
 */
class AscendingNumbersTest {
    @Test
    fun `rising values can have holes`() {
        val rising =
            listOf(
                listOf(1.0, 2.0, 3.0, 4.0, 5.0),
                listOf(null, 2.0, 3.0, 4.0, null),
                listOf(null, null, null, 4.0, null),
                listOf(4.0),
                emptyList(),
            )

        rising.forEach { assertEquals("$it", true, it.areAscending()) }
    }

    @Test
    fun `a value that is not higher than the one before is not rising`() {
        val others =
            listOf(
                listOf(null, null, 5.0, 4.0, null),
                listOf(7.0, 6.0, null),
                listOf(7.0, 8.0, 6.0),
                listOf(1.0, 1.0, 2.0),
            )

        others.forEach { assertEquals("$it", false, it.areAscending()) }
    }

    @Test
    fun `a sample of the values is enough`() {
        val mixed = listOf(10.0, 20.0, 30.0, 5.0, 15.0, 7.0, 43.0, 29.0, 11.0)
        val holes = listOf(null, 10.0, 20.0, 30.0, 5.0, null, 15.0, 7.0, 43.0, 29.0, 11.0, null)

        assertEquals(false, mixed.areAscending(samples = 3))
        assertEquals(false, holes.areAscending(samples = 3))
        listOf(listOf(null, null, 1.0), listOf(1.0, null, null), listOf(null, null, null), listOf(null, 1.0, null))
            .forEach { assertEquals("$it", true, it.areAscending(samples = 3)) }
    }
}
