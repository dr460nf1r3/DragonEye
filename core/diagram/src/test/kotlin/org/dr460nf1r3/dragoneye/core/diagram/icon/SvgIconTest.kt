package org.dr460nf1r3.dragoneye.core.diagram.icon

import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SvgIconTest {
    @Test
    fun `reads the paths and the box`() {
        val icon = svgIconOf("""<svg viewBox="0 0 24 24"><path id="a" d="M2,2H10V10Z"/><path d="M12 12h8v8z"/></svg>""")

        assertEquals(Rect(left = 0f, top = 0f, right = 24f, bottom = 24f), icon?.box)
        assertEquals(Rect(left = 2f, top = 2f, right = 20f, bottom = 20f), icon?.run { path.getBounds() })
    }

    @Test
    fun `a file that is no simple icon gives none`() {
        listOf(
            "",
            "<html></html>",
            """<svg viewBox="0 0 24 24"><circle r="4"/></svg>""",
            """<svg><path d="M2,2H10V10Z"/></svg>""",
            """<svg viewBox="0 0 0 24"><path d="M2,2H10V10Z"/></svg>""",
            """<svg viewBox="0 0 24 24"><path d="M2,2 nonsense"/></svg>""",
            """<svg viewBox="0 0 24 24"><path d="${"M2,2H10V10Z".repeat(20_000)}"/></svg>""",
        ).forEach { assertNull(it.take(80), svgIconOf(it)) }
    }
}
