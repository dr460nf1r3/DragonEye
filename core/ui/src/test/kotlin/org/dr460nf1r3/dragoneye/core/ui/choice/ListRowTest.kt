package org.dr460nf1r3.dragoneye.core.ui.choice

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val ROW = "row"

@RunWith(RobolectricTestRunner::class)
class ListRowTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `the elements of a tall row are in its vertical middle`() {
        var kind by mutableStateOf(TAGGED_ROWS.keys.first())
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) {
                key(kind) { Box(Modifier.width(360.dp).testTag(ROW)) { TAGGED_ROWS.getValue(kind)() } }
            }
        }
        TAGGED_ROWS.keys.forEach { next ->
            kind = next
            compose.waitForIdle()

            val elements =
                listOf(LEADING, TRAILING).flatMap { tag ->
                    val nodes = compose.onAllNodesWithTag(tag, useUnmergedTree = true)
                    List(nodes.fetchSemanticsNodes().size) { nodes[it].middle() }
                }
            val middle = compose.onNodeWithTag(ROW).middle()
            assertEquals(next, elements.map { middle }, elements)
        }
    }

    private fun SemanticsNodeInteraction.middle(): Int =
        with(getUnclippedBoundsInRoot()) { (top + bottom) / 2 }.value.toInt()
}
