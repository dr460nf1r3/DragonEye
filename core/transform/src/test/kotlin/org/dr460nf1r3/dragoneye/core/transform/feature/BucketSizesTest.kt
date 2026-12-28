package org.dr460nf1r3.dragoneye.core.transform.feature

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The sizes that people read well.
 *
 * Some cases are ported from public/app/features/transformers/calculateHeatmap/utils.test.ts of
 * Grafana 13.4.0 (AGPL-3.0-only).
 */
class BucketSizesTest {
    @Test
    fun `reads a duration in milliseconds`() {
        val cases =
            mapOf(
                "1" to 1L,
                "6" to 6L,
                "2.3" to 2L,
                "1ms" to 1L,
                "5MS" to 5L,
                "1s" to 1000L,
                "1h 30m" to 5_400_000L,
                "2d" to 172_800_000L,
                "1.5s" to null,
                "1.2345s" to null,
                "one" to null,
                "20sec" to null,
                "" to null,
            )

        cases.forEach { (text, milliseconds) -> assertEquals(text, milliseconds, bucketMilliseconds(text)) }
    }

    @Test
    fun `takes the largest nice size that is not above the wanted one`() {
        val cases = mapOf(0.0 to 1e-16, 0.0274 to 0.025, 0.95 to 0.95, 1.7 to 1.0, 33.0 to 30.0, 1e30 to 9.5e15)

        cases.forEach { (wanted, size) -> assertEquals("$wanted", size, niceNumberSize(wanted), size * 1e-12) }
        assertEquals(1.0, niceTimeSize(0.2), 0.0)
        assertEquals(900_000.0, niceTimeSize(1_000_000.0), 0.0)
        assertEquals(315_360_000_000.0, niceTimeSize(1e15), 0.0)
    }
}
