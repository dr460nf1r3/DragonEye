package org.dr460nf1r3.dragoneye.architecture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private val COMMENT = Regex("""<!--[\s\S]*?-->""")
private val SPACE = Regex("""\s+""")

/** jscpd ignores the drawables, because all of them have the same header. A copy would only show after a change. */
class DrawableTest {
    @Test
    fun `no two drawables have the same content`() {
        assertTrue("The test found no drawable", drawables.isNotEmpty())
        val copies = drawables.groupBy { it.readText().withoutLayout() }.values.filter { it.size > 1 }
        val correction = "Keep one of them. An icon of two modules is in core:ui, or in core:look if the watch shows it"
        assertEquals(correction, emptyList<Any>(), copies.map { files -> files.map { it.pathInProject } })
    }

    private fun String.withoutLayout() = replace(COMMENT, "").replace(SPACE, " ")
}
