package org.dr460nf1r3.dragoneye.wear.app.look

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.WATCH_SMALL
import org.dr460nf1r3.dragoneye.testing.screens.assertFreeClock
import org.dr460nf1r3.dragoneye.wear.app.LARGEST
import org.dr460nf1r3.dragoneye.wear.app.WatchFrame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val STEPS = 40

// From a list that leaves space for the whole button to one that leaves nearly none.
private val FONT_PERCENTS = 70..110

// The pixels to each side of the middle of the label. The low button has round ends.
private const val LETTERS = 10

// The contrast that the accessibility guidelines ask for, and one that nobody sees.
private const val READABLE = 4.5f
private const val HIDDEN = 1.05f
private const val GLARE = 0.05f
private const val UNTIL_THE_CLOCK_IS_BACK = 3_000L

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class WatchListTest {
    /** The library makes the label of a low button pale, and a list that almost fits leaves the button low. */
    @Test
    @Config(qualifiers = WATCH_SMALL)
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `the label of the button at the edge has its contrast or is not there`() {
        val contrasts = FONT_PERCENTS.map { contrastOfTheButton(fontScale = it / 100f) }

        val pale = contrasts.filter { it > HIDDEN && it < READABLE }
        assertEquals("$contrasts", emptyList<Float>(), pale)
        assertTrue("$contrasts", contrasts.any { it >= READABLE })
    }

    private fun contrastOfTheButton(fontScale: Float): Float {
        var contrast = 0f
        runComposeUiTest {
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                    WatchFrame {
                        WatchList(EdgeAction("Refresh") {}) {
                            title("Old data", Severity.NEUTRAL)
                            text("As of")
                            text("Dec 27")
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(UNTIL_THE_CLOCK_IS_BACK)
            val label = onNodeWithText("Refresh", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            val pixels = onRoot().captureToImage().toPixelMap()
            val row =
                label.center.y
                    .toInt()
                    .coerceAtMost(pixels.height - 1)
            val middle =
                label.center.x
                    .toInt()
                    .coerceAtLeast(LETTERS)
                    .let { it - LETTERS..it + LETTERS }
            val light = middle.map { pixels[it, row].luminance() }
            contrast = (light.max() + GLARE) / (light.min() + GLARE)
        }
        return contrast
    }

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
