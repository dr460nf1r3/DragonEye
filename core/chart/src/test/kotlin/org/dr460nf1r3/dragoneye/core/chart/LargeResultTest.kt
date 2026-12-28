package org.dr460nf1r3.dragoneye.core.chart

import android.os.Looper
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.dr460nf1r3.dragoneye.core.chart.panel.ANY_TOUCH
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleData
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleField
import org.dr460nf1r3.dragoneye.core.chart.sample.samplePanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Numbers
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.testing.screens.waitFor
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.concurrent.atomic.AtomicInteger

private const val COLUMNS = 300
private const val ROWS = 70

// The values that a screen has at the same time.
private const val VISIBLE = 2_000

/** A table with a few rows and many columns has much work too, because it measures the texts of the columns. */
@RunWith(RobolectricTestRunner::class)
class LargeResultTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `the columns of a table are measured on another thread`() {
        val reads = AtomicInteger()
        val fields =
            List(COLUMNS) { column ->
                val values =
                    WatchedList(
                        size = ROWS,
                        onRead = { if (Looper.myLooper() == Looper.getMainLooper()) reads.incrementAndGet() },
                        valueOf = Int::toDouble,
                    )
                sampleField("c$column", Numbers(values))
            }
        val panel = samplePanel(PanelContent.Table(hasHeader = true, sort = emptyList()))
        val data = sampleData(Frame(refId = "A", name = null, fields = fields))

        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) { Column { PanelChart(panel, data, touch = ANY_TOUCH) } }
        }
        compose.waitFor("The table has no columns") {
            compose.onAllNodes(hasText("c1")).fetchSemanticsNodes().isNotEmpty()
        }

        compose.onNodeWithText("c1").assertIsDisplayed()
        assertTrue("${reads.get()} values", reads.get() < VISIBLE)
    }
}
