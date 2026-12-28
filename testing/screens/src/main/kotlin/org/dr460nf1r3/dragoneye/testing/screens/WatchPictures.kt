package org.dr460nf1r3.dragoneye.testing.screens

import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.v2.runComposeUiTest
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage

const val WATCH_SMALL = RobolectricDeviceQualifiers.WearOSSmallRound
const val WATCH_LARGE = RobolectricDeviceQualifiers.WearOSLargeRound

@OptIn(ExperimentalRoborazziApi::class)
private val CutToTheRoundDisplay =
    RoborazziOptions(recordOptions = RoborazziOptions.RecordOptions(applyDeviceCrop = true))

private const val SWIPES = 10
private const val UNTIL_SCROLL_BAR_IS_GONE = 5_000L

/**
 * Shows the round display, so the image has what a user loses at the edge. The [content] brings its theme, because the
 * watch has another Material library than the phone. The scroll bar fades with the clock, which the test moves itself.
 * With [isAtEnd], the image has the lower end of a list. Each element that reacts to a tap has the 48 dp of a finger, and
 * the clock covers no text.
 */
@OptIn(ExperimentalTestApi::class)
fun watchPicture(
    name: String,
    isAtEnd: Boolean = false,
    hasClock: Boolean = !isAtEnd,
    content: @Composable () -> Unit,
) {
    runComposeUiTest {
        setContent(content)
        if (isAtEnd) onNode(hasScrollAction()).performTouchInput { repeat(SWIPES) { swipeUp() } }
        mainClock.advanceTimeBy(UNTIL_SCROLL_BAR_IS_GONE)
        onRoot().captureRoboImage(pathOf(name), roborazziOptions = CutToTheRoundDisplay)
        assertTouchTargets()
        assertFreeClock(hasClock)
    }
}

/** For a tile, which the system draws with views. */
fun watchPicture(
    name: String,
    view: View,
) {
    view.captureRoboImage(filePath = pathOf(name), roborazziOptions = CutToTheRoundDisplay)
}
