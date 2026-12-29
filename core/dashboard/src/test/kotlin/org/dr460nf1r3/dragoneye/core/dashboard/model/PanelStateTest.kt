package org.dr460nf1r3.dragoneye.core.dashboard.model

import org.dr460nf1r3.dragoneye.core.dashboard.START
import org.dr460nf1r3.dragoneye.core.dashboard.periodOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class PanelStateTest {
    private var reads = 0

    @Test
    fun `a comparison with the result before does not read its values`() {
        val before = result()
        val next = result()

        assertNotEquals(before, next)
        assertEquals(before, before)
        assertEquals(before.hashCode(), before.hashCode())
        assertEquals("reads", 0, reads)
    }

    private fun result(): PanelState {
        val values =
            object : AbstractList<Double>() {
                override val size: Int = 3

                override fun get(index: Int): Double = index.toDouble().also { reads++ }
            }
        val frame =
            Frame(
                refId = "A",
                name = null,
                fields =
                    listOf(
                        Field(name = "value", labels = emptyMap(), displayName = null, column = Column.Numbers(values)),
                    ),
            )
        return PanelState.Ready(
            data = PanelData(listOf(frame), errors = emptyMap()),
            range = periodOf(start = START, end = START.plusSeconds(1)),
            readAt = START,
        )
    }
}
