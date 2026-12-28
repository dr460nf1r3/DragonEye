package org.dr460nf1r3.dragoneye.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.Instant

class TimeRangeTest {
    private val noon = Instant.parse("2026-12-26T12:00:00Z")

    @Test
    fun `refuses a range that ends before it starts`() {
        val error =
            assertThrows(IllegalArgumentException::class.java) {
                TimeRange(start = noon, end = noon.minusSeconds(1))
            }

        assertEquals(
            "A time range must end after it starts: 2026-12-26T12:00:00Z to 2026-12-26T11:59:59Z",
            error.message,
        )
    }

    @Test
    fun `refuses an empty range`() {
        assertThrows(IllegalArgumentException::class.java) { TimeRange(start = noon, end = noon) }
    }
}
