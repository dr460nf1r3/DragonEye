package org.dr460nf1r3.dragoneye.architecture

import com.lemonappdev.konsist.api.Konsist
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

private const val PAGES = "core/ui/src/main/kotlin/org/dr460nf1r3/dragoneye/core/ui/address/DocumentationPage.kt"
private const val DOCUMENTATION = "docs/src/content/docs"

private val PAGE = Regex("""\("([\w-]+)/#([\w-]+)"\)""")
private val HEADING = Regex("""(?m)^#{2,} (.+)$""")
private val NOT_IN_AN_ANCHOR = Regex("""[^\w -]""")

/** A link of the app to a heading that has another name opens the page at its start, and no other check sees it. */
class DocumentationPageTest {
    @Test
    fun `each address of the documentation in the app has a page and a heading`() {
        val pages = PAGE.findAll(File(Konsist.projectRootPath, PAGES).readText()).map { it.destructured }.toList()
        assertTrue("The test found no address in $PAGES", pages.isNotEmpty())

        val missing = pages.filterNot { (page, anchor) -> anchor in anchorsOf(page) }

        assertEquals("Correct the address in $PAGES", emptyList<String>(), missing.map { it.toList().toString() })
    }

    private fun anchorsOf(page: String): List<String> {
        val text = File(Konsist.projectRootPath, "$DOCUMENTATION/$page.md").takeIf { it.isFile }?.readText().orEmpty()
        return HEADING.findAll(text).map { it.groupValues[1].toAnchor() }.toList()
    }

    private fun String.toAnchor(): String =
        lowercase().replace(NOT_IN_AN_ANCHOR, "").replace(oldChar = ' ', newChar = '-')
}
