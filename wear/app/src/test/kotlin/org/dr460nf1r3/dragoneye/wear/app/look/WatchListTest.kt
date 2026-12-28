package org.dr460nf1r3.dragoneye.wear.app.look

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.v2.runComposeUiTest
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.WATCH_SMALL
import org.dr460nf1r3.dragoneye.testing.screens.assertFreeClock
import org.dr460nf1r3.dragoneye.wear.app.LARGEST
import org.dr460nf1r3.dragoneye.wear.app.WatchFrame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val STEPS = 40
private const val UNTIL_THE_CLOCK_IS_BACK = 3_000L

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class WatchListTest {
    /** Wear OS shows the clock again when the user stops to scroll, wherever the list is then. */
    @Test
    @Config(qualifiers = GERMAN + WATCH_SMALL, fontScale = LARGEST)
    fun `the clock covers no text at any place of a list`() =
        runComposeUiTest {
            setContent {
                WatchFrame {
                    WatchList(EdgeAction("Quittieren") {}) {
                        title("DiskFull")
                        repeat(times = 8) { text("The disk of db-$it is full") }
                    }
                }
            }
            assertFreeClock(isShown = true)
            repeat(STEPS) {
                onNode(hasScrollAction()).performTouchInput {
                    swipe(
                        start = center,
                        end = center.copy(y = center.y - viewConfiguration.touchSlop - 8),
                        durationMillis = 400,
                    )
                }
                mainClock.advanceTimeBy(UNTIL_THE_CLOCK_IS_BACK)
                assertFreeClock(isShown = false)
            }
        }
}
