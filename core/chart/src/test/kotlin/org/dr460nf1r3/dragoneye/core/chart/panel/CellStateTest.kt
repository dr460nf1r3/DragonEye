package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import org.dr460nf1r3.dragoneye.core.chart.LIMITS
import org.dr460nf1r3.dragoneye.core.chart.PanelChart
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleData
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleField
import org.dr460nf1r3.dragoneye.core.chart.sample.samplePanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle.Look
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.BarGauge.DisplayMode
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.BarGauge.ValueMode
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** A screen reader says the state that the eye sees as a colour and a shape. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h700dp")
class CellStateTest {
    @get:Rule
    val compose = createComposeRule()

    private var look by mutableStateOf<Look>(Look.ColoredText)

    @Test
    fun `a row says the state of each value that has the colour of a state`() {
        compose.setContent { Themed { key(look) { Table(look, isLarge = false) } } }

        for (next in listOf(
            Look.ColoredText,
            Look.ColoredBackground(),
            Look.Gauge(DisplayMode.BASIC, ValueMode.TEXT),
            Look.Sparkline(),
        )) {
            look = next
            compose.waitForIdle()

            compose.onNodeWithContentDescription("Used: 96%, state critical").assertIsDisplayed()
            compose.onNodeWithContentDescription("Used: 41%, state OK").assertIsDisplayed()
        }
    }

    @Test
    fun `the details of a row say it too`() {
        compose.setContent { Themed { Table(look, isLarge = true) } }

        compose.onNodeWithContentDescription("Used: 96%, state critical").performClick()

        compose.onAllNodesWithContentDescription("Used: 96%, state critical").assertCountEquals(2)
    }
}

@Composable
private fun Table(
    look: Look,
    isLarge: Boolean,
) {
    val used = sampleField("Used", Column.Numbers(listOf(96.0, 41.0)))
    PanelChart(
        panel =
            samplePanel(
                PanelContent.Table(hasHeader = true, sort = emptyList()),
                LIMITS.copy(cell = CellStyle(look = look)),
            ),
        data = sampleData(Frame(refId = "A", name = null, fields = listOf(used))),
        touch = ANY_TOUCH.takeIf { isLarge },
    )
}
