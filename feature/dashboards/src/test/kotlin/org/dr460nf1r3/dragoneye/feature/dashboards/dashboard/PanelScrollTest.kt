package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.GridPosition
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.feature.dashboards.WORKING
import org.dr460nf1r3.dragoneye.feature.dashboards.panel
import org.dr460nf1r3.dragoneye.feature.dashboards.tableResult
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val DASHBOARD = "Hosts"
private const val PANEL = "Load of each host"

private val INTO_TABLE = 200.dp
private val DISTANCE = 120.dp

/** A swipe that starts in a table on the dashboard. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = PHONE)
class PanelScrollTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a swipe in a long table moves neither the dashboard nor its bar`() {
        show(rows = 60)
        val before = positions()

        repeat(3) { swipeInTable() }

        compose.onNodeWithText("node-0").assertDoesNotExist()
        assertEquals(before, positions())
    }

    @Test
    fun `a swipe in a table that shows all rows moves the dashboard and its bar`() {
        show(rows = 2)
        val (bar, panel) = positions()

        swipeInTable()

        val (newBar, newPanel) = positions()
        assertTrue("$newBar", newBar < bar)
        assertTrue("$newPanel", newPanel < panel)
    }

    // Slow, so the dashboard does not fling away.
    private fun swipeInTable() {
        val start = topOf(PANEL) + INTO_TABLE
        compose.onRoot().performTouchInput {
            swipeUp(startY = start.toPx(), endY = (start - DISTANCE).toPx(), durationMillis = 2_000)
        }
        compose.waitForIdle()
    }

    private fun positions(): Pair<Dp, Dp> = topOf(DASHBOARD) to topOf(PANEL)

    private fun topOf(text: String): Dp = compose.onNodeWithText(text).getUnclippedBoundsInRoot().top

    private fun show(rows: Int) {
        val table =
            panel(
                key = "table",
                title = PANEL,
                grid = GridPosition(x = 0, y = 0, width = 24, height = 8),
                content = PanelContent.Table(hasHeader = true, sort = emptyList()),
            )
        val charts =
            List(4) { panel(key = "$it", grid = GridPosition(x = 0, y = 8 * (it + 1), width = 24, height = 8)) }
        val row = PanelRow(key = "0", title = null, isCollapsed = false, panels = listOf(table) + charts)
        val nodes = tableResult("Host" to Column.Texts(List(rows) { "node-$it" }))
        compose.setContent {
            Themed {
                DashboardAtNow(
                    WORKING.copy(
                        title = DASHBOARD,
                        variables = emptyList(),
                        rows = listOf(row),
                        results = mapOf(table.key to nodes),
                    ),
                )
            }
        }
    }
}
