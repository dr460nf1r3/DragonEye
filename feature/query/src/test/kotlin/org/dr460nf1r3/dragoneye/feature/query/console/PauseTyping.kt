package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.compose.ui.test.junit4.ComposeTestRule
import org.robolectric.shadows.ShadowLooper
import java.util.concurrent.TimeUnit

/** The suggestions for a typed text come after a short pause. */
internal fun ComposeTestRule.pauseTyping() {
    waitForIdle()
    ShadowLooper.idleMainLooper(TYPING_PAUSE.inWholeMilliseconds, TimeUnit.MILLISECONDS)
    waitForIdle()
}
