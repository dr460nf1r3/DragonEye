package org.dr460nf1r3.dragoneye.core.wear

import org.dr460nf1r3.dragoneye.core.model.Dated
import org.dr460nf1r3.dragoneye.core.model.Reading
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERTS
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration

class PhoneDataTest {
    private val content = WatchContent(emptyMap(), details = null)
    private val home = SAMPLE_WATCH_ALERTS

    @Test
    fun `the newest item of a profile wins, for example after a new phone`() {
        val old = home.copy(name = "Old", reading = Reading(Dated(content, NOW - Duration.ofDays(1))))
        val never = home.copy(name = "Never", reading = Reading())

        assertEquals(PhoneData.Alerts(listOf(home)), PhoneData.from(listOf(never, old, home).map { it.toBytes() }))
    }
}
