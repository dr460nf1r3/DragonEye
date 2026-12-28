package org.dr460nf1r3.dragoneye.feature.dashboards.link

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onNodeWithText
import org.dr460nf1r3.dragoneye.testing.screens.tap
import org.junit.Assert.assertEquals

internal const val RUNBOOK = "https://docs.example/runbook"

/** The [opened] pages only get the runbook after the user saw its whole address. */
internal fun ComposeContentTestRule.assertAsksForRunbook(opened: List<Any>) {
    tap("Runbook")
    onNodeWithText(RUNBOOK).assertIsDisplayed()
    assertEquals(emptyList<Any>(), opened)

    tap("Open")

    assertEquals(listOf(RUNBOOK), opened)
}
