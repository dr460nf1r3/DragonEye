package org.dr460nf1r3.dragoneye.core.chart.plot

import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import org.dr460nf1r3.dragoneye.testing.screens.waitFor

/** Waits until no part of the chart comes from another thread any more. */
internal fun ComposeContentTestRule.awaitCalculation() {
    waitFor("The chart still calculates") {
        onAllNodesWithContentDescription("Calculating the chart", substring = true).fetchSemanticsNodes().isEmpty()
    }
}
