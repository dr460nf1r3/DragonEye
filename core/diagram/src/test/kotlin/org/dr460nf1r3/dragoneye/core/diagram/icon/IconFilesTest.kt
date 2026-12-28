package org.dr460nf1r3.dragoneye.core.diagram.icon

import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.diagram.PanelFiles
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val ICON = """<svg viewBox="0 0 24 24"><path d="M0 0h24v24z"/></svg>"""

@RunWith(RobolectricTestRunner::class)
class IconFilesTest {
    @Test
    fun `an icon that is missing, broken or slow does not hide the others`() =
        runTest {
            val files =
                PanelFiles { path ->
                    when (path) {
                        "good.svg" -> Outcome.Success(ICON)
                        "broken.svg" -> Outcome.Success("<html>")
                        "slow.svg" -> awaitCancellation()
                        else -> Outcome.Failure(StackError.NotFound)
                    }
                }

            val icons = files.icons(setOf("good.svg", "broken.svg", "slow.svg", "missing.svg"))

            assertEquals(setOf("good.svg"), icons.keys)
        }

    @Test
    fun `the name of an icon is a file of Grafana`() {
        assertEquals("img/icons/unicons/database.svg", iconPath("database"))
    }
}
