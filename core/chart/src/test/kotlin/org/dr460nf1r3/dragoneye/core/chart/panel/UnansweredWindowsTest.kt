package org.dr460nf1r3.dragoneye.core.chart.panel

import org.junit.Assert.assertEquals
import org.junit.Test

class UnansweredWindowsTest {
    private val windows = UnansweredWindows()

    @Test
    fun `shows the newest window until the caller has it`() {
        windows.add(given = START, window = 1L..11)
        windows.add(given = START, window = 2L..12)
        assertEquals(2L..12, windows.newest(START))

        windows.answer(1L..11)
        assertEquals("An old answer does not move the chart back", 2L..12, windows.newest(1L..11))

        windows.add(given = 1L..11, window = 3L..13)
        windows.answer(3L..13)
        assertEquals(3L..13, windows.newest(3L..13))
    }

    @Test
    fun `a window that the chart did not show is a decision of the caller`() {
        windows.add(given = START, window = 1L..11)
        windows.add(given = START, window = 2L..12)

        assertEquals(50L..60, windows.newest(50L..60))
    }

    @Test
    fun `a reset after the last answer shows the window from before the gesture`() {
        windows.add(given = START, window = 1L..11)
        windows.answer(1L..11)

        assertEquals(START, windows.newest(START))
    }

    private companion object {
        val START = 0L..10
    }
}
