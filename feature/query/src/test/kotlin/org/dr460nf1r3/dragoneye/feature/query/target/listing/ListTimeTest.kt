package org.dr460nf1r3.dragoneye.feature.query.target.listing

import org.dr460nf1r3.dragoneye.feature.query.target.LISTED_AT
import org.dr460nf1r3.dragoneye.feature.query.target.listedBefore
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.ZoneOffset
import kotlin.time.Duration
import kotlin.time.Duration.Companion.microseconds
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds

@RunWith(RobolectricTestRunner::class)
class ListTimeTest {
    private val time = ListTime(LISTED_AT, ZoneOffset.UTC)

    @Test
    fun `a server whose clock is ahead does nothing in the future`() {
        assertEquals("12 seconds ago", time.ago(listedBefore(seconds = 12)))
        assertEquals("0 seconds ago", time.ago(listedBefore(seconds = -30)))
    }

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
