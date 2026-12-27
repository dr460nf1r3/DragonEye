package org.dr460nf1r3.dragoneye.feature.dashboards

import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import org.dr460nf1r3.dragoneye.testing.screens.FeltHaptics
import org.junit.Assert.assertEquals

/** A tap on the round arrow has one haptic. */
internal fun ComposeTestRule.assertRefreshIsFelt(haptics: FeltHaptics) {
    onNodeWithContentDescription("Refresh").performClick()

    assertEquals(listOf(HapticFeedbackType.Confirm), haptics.felt)
}
