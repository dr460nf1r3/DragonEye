package org.dr460nf1r3.dragoneye.core.chart.event

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.core.chart.math.toWindow
import org.dr460nf1r3.dragoneye.core.chart.panel.HeldThread
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_RANGE
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MarkCalculationTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `the marks come from another thread, and the old ones stay until then`() {
        val otherThread = HeldThread(compose)
        var events by mutableStateOf<List<ChartEvent>>(listOf(annotation(start = 20)))
        var marks: EventMarks? = null
        compose.setContent {
            marks = rememberMarks(StableList(events), SAMPLE_RANGE.toWindow(), otherThread.threads)
        }
        compose.waitForIdle()
        assertEquals(EventMarks(), marks)

        otherThread.finish()
        assertEquals(1, marks?.run { annotations.size })

        events = events + annotation(start = 30)
        compose.waitForIdle()
        assertEquals(1, marks?.run { annotations.size })

        otherThread.finish()
        assertEquals(2, marks?.run { annotations.size })
    }
}
