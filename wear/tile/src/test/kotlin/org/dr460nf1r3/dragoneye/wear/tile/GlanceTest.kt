package org.dr460nf1r3.dragoneye.wear.tile

import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.wear.PhoneData
import org.dr460nf1r3.dragoneye.core.wear.isCurrent
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERTS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant

class GlanceTest {
    @Test
    fun `the data becomes old half an hour after a good answer`() {
        val end = READ_AT + Duration.ofMinutes(30)

        val change = COUNTS.later.single()

        assertEquals(end, change.from)
        assertTrue(change.overview.isOld)
        assertTrue(SAMPLE_WATCH_ALERTS.glance(now = end).later.isEmpty())
        assertTrue(SAMPLE_WATCH_ALERTS.glance(problem = ReadProblem.UNREACHABLE).later.isEmpty())
    }

    @Test
    fun `each profile becomes old at its own time without a gap`() {
        val last = checkNotNull(SAMPLE_WATCH_ALERTS.reading.last)
        val earlier = last.copy(readAt = READ_AT - Duration.ofMinutes(10))
        val work = SAMPLE_WATCH_ALERTS.copy(profile = ProfileId("work"), isActive = false)
        val data = PhoneData.Alerts(listOf(SAMPLE_WATCH_ALERTS, work.copy(reading = work.reading.copy(last = earlier))))
        val (first, second) = listOf(20L, 30L).map { READ_AT + Duration.ofMinutes(it) }

        val timeline = data.toGlance(READ_AT).timeline { overview -> overview.states.count { it.isCurrent } }

        assertEquals(
            listOf(
                Timeline.Part(from = Instant.EPOCH, until = first, content = 2),
                Timeline.Part(from = first, until = second, content = 1),
            ),
            timeline.limited,
        )
        assertEquals(0, timeline.last)
    }
}
