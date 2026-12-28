package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.dashboard.model.FlameGraphContent
import org.dr460nf1r3.dragoneye.core.diagram.Diagram
import org.dr460nf1r3.dragoneye.core.diagram.dataOf
import org.dr460nf1r3.dragoneye.core.diagram.diagram
import org.dr460nf1r3.dragoneye.core.diagram.panelOf
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h700dp")
class FunctionRowTest {
    @get:Rule
    val compose = createComposeRule()

    /** The texts give the row its height, and a small font takes some of it. */
    @Test
    @Config(fontScale = 0.85f)
    fun `a function is large enough for a finger with the smallest font`() {
        val scene = (checkNotNull(diagram(panelOf(FlameGraphContent()), dataOf(shopProfile()))) as Diagram.Flames).scene
        compose.setContent { Themed { FunctionList(scene, onOpen = {}) } }
        val row = hasText("runtime.", substring = true) and hasClickAction()
        compose.waitUntil { compose.onAllNodes(row).fetchSemanticsNodes().isNotEmpty() }

        val rows = compose.onAllNodes(row)
        repeat(rows.fetchSemanticsNodes().size) { rows[it].assertHeightIsAtLeast(48.dp) }
    }
}
