package org.dr460nf1r3.dragoneye.core.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

private val NOW: Instant = Instant.parse("2026-12-28T12:00:00Z")

class FreshnessTest {
    @Test
    fun `a value is current for less than 30 minutes`() {
        val ages = listOf(0L, 1_799L, 1_800L, 7_200L)

        assertEquals(listOf(true, true, false, false), ages.map { NOW.minusSeconds(it).isFreshAt(NOW) })
    }

    @Test
    fun `a value from more than one minute in the future has no known age`() {
        val times = listOf(60L, 61L).map(NOW::plusSeconds)

        assertEquals(listOf(true, false), times.map { it.isFreshAt(NOW) })
        assertEquals(listOf(true, false), times.map { it.hasKnownAgeAt(NOW) })
    }
}
