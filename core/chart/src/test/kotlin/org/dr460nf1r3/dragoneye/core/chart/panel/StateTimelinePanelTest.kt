package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.CHECKS
import org.dr460nf1r3.dragoneye.core.chart.HISTORY
import org.dr460nf1r3.dragoneye.core.chart.data.fieldsOf
import org.dr460nf1r3.dragoneye.core.chart.data.panelOf
import org.dr460nf1r3.dragoneye.core.chart.data.statusHistoryModel
import org.dr460nf1r3.dragoneye.core.chart.data.style
import org.dr460nf1r3.dragoneye.core.chart.format.ENGLISH_UTC
import org.dr460nf1r3.dragoneye.core.chart.math.toWindow
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_RANGE
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleSeries
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Eight checks, of which only the sixth one is down. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h700dp")
class StateTimelinePanelTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a card has whole rows and says that one of the others is critical`() {
        show(height = 160.dp)

        compose.onNodeWithContentDescription("more, state critical", substring = true).assertIsDisplayed()
        compose.onAllNodes(hasScrollAction()).assertCountEquals(0)
    }

    @Test
    fun `a card with space for all rows does not say more`() {
        show(height = 500.dp)

        compose.onAllNodes(hasMore()).assertCountEquals(0)
    }

    @Test
    fun `a page of the dashboard says how many rows it leaves out`() {
        show(height = 500.dp, rowsPerPage = 6)

        compose.onNodeWithContentDescription("+2 more").assertIsDisplayed()
    }

    private fun hasMore() = hasContentDescription("more", substring = true)

    private fun show(
        height: Dp,
        rowsPerPage: Int? = null,
    ) {
        val content = HISTORY.copy(rowsPerPage = rowsPerPage)
        val series = Array(8) { row -> sampleSeries("web-$row", List(4) { if (row == 5) 0.0 else 1.0 }) }
        val fields = fieldsOf(*series, panel = panelOf(content, CHECKS.panel.fields.defaults))
        val model = statusHistoryModel(fields, SAMPLE_RANGE.toWindow(), ENGLISH_UTC)
        compose.setContent {
            Themed {
                Box(Modifier.size(width = 340.dp, height = height)) {
                    StateTimelinePanel(
                        page = model.firstPage(content.rowsPerPage, content.legend, ENGLISH_UTC),
                        style = content.style,
                        region = ENGLISH_UTC,
                    )
                }
            }
        }
    }
}
