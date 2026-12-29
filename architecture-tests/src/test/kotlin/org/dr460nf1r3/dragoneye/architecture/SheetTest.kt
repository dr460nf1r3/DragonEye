package org.dr460nf1r3.dragoneye.architecture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Each sheet has a title and a button that closes it, and it opens at the height of its content. */
class SheetTest {
    private val pages = productionFiles.filter { PAGE.containsMatchIn(it.text) }
    private val sheets = productionFiles.filter { SHEET.containsMatchIn(it.text) }

    @Test
    fun `each sheet gives its page the way to close it`() {
        assertTrue("Konsist found no sheet", sheets.isNotEmpty())
        val missing =
            sheets.filter { file ->
                SHEET.findAll(file.text).any { call ->
                    val close = call.groupValues[1]
                    close.isEmpty() || !file.text.substring(call.range.last + 1).contains(Regex("""\b$close\b"""))
                }
            }
        val correction = "Name the parameter of the content, and give it to ChoicePage or ChoiceForm as onClose"
        assertEquals(correction, emptyList<String>(), missing.map { it.name })
    }

    @Test
    fun `no page of a sheet has a state that fills the screen`() {
        assertTrue("Konsist found no page", pages.isNotEmpty())
        pages.assertNone("Use AwaitedContent, because the sheet would open at its full height and then shrink") {
            SCREEN_STATE.containsMatchIn(it.text)
        }
    }

    private companion object {
        const val ARGUMENTS = """\((?:[^()]|\((?:[^()]|\([^()]*\))*\))*\)"""

        /** A call has its content after the arguments. The group is empty if the parameter has no name. */
        val SHEET = Regex("""(?<!fun )\bChoiceSheet$ARGUMENTS\s*\{\s*(?:(\w+)\s*->)?""")
        val PAGE = Regex("""(?<!fun )\bChoice(?:Page|Form)\(""")
        val SCREEN_STATE = Regex("""\b(?:LoadingState|EmptyState|EmptyListState|ErrorState|MissingSetup)\(""")
    }
}
