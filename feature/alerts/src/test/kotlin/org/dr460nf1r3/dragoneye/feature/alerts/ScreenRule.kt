package org.dr460nf1r3.dragoneye.feature.alerts

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.testing.screens.FeltHaptics
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.assertTouchTargets
import org.dr460nf1r3.dragoneye.testing.screens.pathOf
import org.junit.Assert.assertEquals
import org.robolectric.shadows.ShadowLooper
import java.util.concurrent.TimeUnit

/** Runs the work of the view models too, for which Compose does not wait. */
internal fun ComposeContentTestRule.settle() {
    repeat(2) {
        waitForIdle()
        ShadowLooper.idleMainLooper(1, TimeUnit.SECONDS)
    }
    waitForIdle()
}

internal fun ComposeContentTestRule.show(
    haptics: FeltHaptics = FeltHaptics(),
    content: @Composable () -> Unit,
) {
    setContent { Themed(haptics = haptics, content = content) }
    settle()
}

/** Compares all windows with the reference image, so a dialog and a menu are in it. */
internal fun ComposeContentTestRule.screenPicture(
    name: String,
    content: @Composable () -> Unit,
) {
    show(content = content)
    screenPicture(name)
}

@OptIn(ExperimentalRoborazziApi::class)
internal fun ComposeContentTestRule.screenPicture(name: String) {
    waitForIdle()
    captureScreenRoboImage(pathOf(name))
    assertTouchTargets()
}

/** Taps the undo of the message, which expires the only silence. */
internal fun ComposeContentTestRule.undo(bench: AlertBench) {
    onNodeWithText("Undo").performClick()
    settle()

    val silence = bench.silences.silences.single()
    assertEquals(SilenceState.EXPIRED, silence.state)
    onNodeWithText("Undone").assertIsDisplayed()
}
