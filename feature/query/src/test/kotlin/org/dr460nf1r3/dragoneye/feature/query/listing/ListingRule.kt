package org.dr460nf1r3.dragoneye.feature.query.listing

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.robolectric.shadows.ShadowLooper

/** Lets the view model answer too, because Compose only waits for its own work. */
internal fun ComposeContentTestRule.answered() {
    waitForIdle()
    ShadowLooper.idleMainLooper()
    waitForIdle()
}

internal fun ComposeContentTestRule.open(
    restoration: StateRestorationTester,
    content: @Composable () -> Unit,
) {
    restoration.setContent { Themed { AtTime(LISTED_AT, content) } }
    answered()
}
