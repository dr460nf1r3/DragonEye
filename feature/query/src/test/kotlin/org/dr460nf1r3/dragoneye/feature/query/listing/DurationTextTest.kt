package org.dr460nf1r3.dragoneye.feature.query.listing

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.microseconds
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds

class DurationTextTest {
    @Test
    fun `a duration has the notation of Prometheus and no digits that nobody needs`() {
        val durations =
            listOf(
                Duration.ZERO to "0s",
                40.microseconds to "0.04ms",
                1_234_567.nanoseconds to "1.2ms",
                345_678.microseconds to "345ms",
                15.seconds to "15s",
                1_234.milliseconds to "1.234s",
                90.minutes to "1h 30m",
            )

        assertEquals(durations.map { it.second }, durations.map { it.first.text() })
    }
}
