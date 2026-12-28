package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.ui.test.junit4.ComposeTestRule
import kotlinx.coroutines.test.StandardTestDispatcher
import org.dr460nf1r3.dragoneye.core.dashboard.CalculationThreads

/** Only works when the test wants it, so work of the main thread is visible before that. */
internal class HeldThread(
    private val compose: ComposeTestRule,
) {
    private val dispatcher = StandardTestDispatcher()
    val threads = CalculationThreads(dispatcher)

    fun finish() {
        compose.waitForIdle()
        dispatcher.scheduler.advanceUntilIdle()
        compose.waitForIdle()
    }
}
