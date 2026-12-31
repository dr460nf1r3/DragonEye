package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

private val ALWAYS_MENU = { _: Int -> 2 }

class BarSpaceTest {
    @Test
    fun `only as many icons move as the title needs`() {
        assertEquals(2, icons(title = 100))
        assertEquals(1, icons(title = 140))
        assertEquals(0, icons(title = 200))
    }

    @Test
    fun `all icons move if the title does not fit`() {
        assertEquals(0, icons(title = 900))
    }

    @Test
    fun `a single icon stays if the menu would take its place`() {
        val menuForMoved = { icons: Int -> if (icons == 0) 1 else 0 }
        val space = BarSpace(width = 100.dp, title = 90.dp, icon = 48.dp)

        assertEquals(1, space.icons(limit = 1, others = menuForMoved))
    }

    private fun icons(title: Int) =
        BarSpace(width = 300.dp, title = title.dp, icon = 48.dp).icons(limit = 2, others = ALWAYS_MENU)
}
