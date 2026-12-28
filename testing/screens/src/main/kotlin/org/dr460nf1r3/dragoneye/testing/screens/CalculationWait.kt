package org.dr460nf1r3.dragoneye.testing.screens

import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.ComposeContentTestRule

private val CALCULATING =
    listOf("Calculating the chart", "Diagramm wird berechnet")
        .map { hasContentDescription(it, substring = true) }
        .reduce { english, german -> english or german }

/** Waits until no part of a chart or a diagram comes from another thread any more. */
fun ComposeContentTestRule.awaitCalculation() {
    waitFor("The panel still calculates") { onAllNodes(CALCULATING).fetchSemanticsNodes().isEmpty() }
}
