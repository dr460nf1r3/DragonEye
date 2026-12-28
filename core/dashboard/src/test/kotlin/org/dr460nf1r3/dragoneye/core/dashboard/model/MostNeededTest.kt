package org.dr460nf1r3.dragoneye.core.dashboard.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class MostNeededTest {
    private val note = ChartEvent.Annotation(start = timeAt(9), end = null, text = "", tags = emptyList(), color = "")
    private val firing = alert(minute = 1, isFiring = true)
    private val pending = alert(minute = 8, isFiring = false)
    private val ended = alert(minute = 7, isFiring = true).copy(isActive = false)
    private val events = listOf(note, ended, pending, firing)

    @Test
    fun `an alert that fires now stays before a newer one that waits`() {
        assertEquals(listOf(firing), events.mostNeeded(1))
        assertEquals(listOf(firing, pending, note), events.mostNeeded(3))
    }

    @Test
    fun `without too many events the order stays`() = assertEquals(events, events.mostNeeded(4))

    private fun alert(
        minute: Long,
        isFiring: Boolean,
    ) = ChartEvent.AlertState(
        start = timeAt(minute),
        end = timeAt(10),
        name = "Load",
        severity = null,
        isFiring = isFiring,
        isActive = true,
    )

    private fun timeAt(minute: Long) = Instant.ofEpochSecond(minute * 60)
}
