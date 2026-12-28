package org.dr460nf1r3.dragoneye.core.chart.plot

import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onAllNodesWithContentDescription

private const val PATIENCE = 10_000L

/** Waits until no part of the chart comes from another thread any more. */
internal fun ComposeContentTestRule.awaitCalculation() {
    waitUntil(PATIENCE) {
        onAllNodesWithContentDescription("Calculating the chart", substring = true).fetchSemanticsNodes().isEmpty()
    }
}
