package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.BARS
import org.dr460nf1r3.dragoneye.core.chart.data.BarChartResult
import org.dr460nf1r3.dragoneye.core.chart.data.barChart
import org.dr460nf1r3.dragoneye.core.chart.data.fieldsOf
import org.dr460nf1r3.dragoneye.core.chart.data.panelOf
import org.dr460nf1r3.dragoneye.core.chart.data.tableOf
import org.dr460nf1r3.dragoneye.core.chart.format.ENGLISH_UTC
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Numbers
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Texts
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class VerticalBarsTest {
    @get:Rule
    val compose = createComposeRule()

    private var cursor by mutableStateOf<Long?>(null)
    private var drawings = 0
    private var cursorReads = 0

    @Test
    fun `a move of the cursor does not draw the bars again`() {
        val table = tableOf("name" to Texts(listOf("a", "b")), "x" to Numbers(listOf(1.0, 2.0)))
        val result = barChart(fieldsOf(table, panel = panelOf(BARS)), BARS, ENGLISH_UTC)
        val model = (result as BarChartResult.Ready).model
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) {
                VerticalBars(
                    model = model,
                    content = BARS,
                    window = model.places.window,
                    cursor = { cursor.also { cursorReads++ } },
                    modifier = Modifier.size(200.dp),
                    input = { Modifier.drawBehind { drawings++ } },
                )
            }
        }
        compose.waitForIdle()
        val (before, reads) = drawings to cursorReads

        cursor = model.places.placeOf(1)
        compose.waitForIdle()

        assertTrue("$before drawings", before > 0)
        assertTrue("the cursor is drawn", cursorReads > reads)
        assertEquals(before, drawings)
    }
}
