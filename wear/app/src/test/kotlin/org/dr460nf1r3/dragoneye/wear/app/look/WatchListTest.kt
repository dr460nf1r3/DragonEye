package org.dr460nf1r3.dragoneye.wear.app.look

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.onAllNodesWithText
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

// The rows at the lower end of the display, which only the button reaches.
private const val EDGE = 24
private const val DARK = 0.01f

// The contrast that the accessibility guidelines ask for.
private const val READABLE = 4.5f
private const val GLARE = 0.05f
private const val UNTIL_THE_CLOCK_IS_BACK = 3_000L

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class WatchListTest {
    /** The library makes the label of a low button pale, and a list that almost fits leaves the button low. */
    @Test
    @Config(qualifiers = WATCH_SMALL)
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `the button at the edge has a label that is readable or is not there`() {
        val buttons = FONT_PERCENTS.associateWith { edgeAt(fontScale = it / 100f) }

        val (visible, hidden) = buttons.entries.partition { it.value.isVisible }
        assertEquals("$buttons", emptyList<Any>(), visible.filter { it.value.contrast < READABLE })
        assertTrue("$buttons", visible.isNotEmpty() && hidden.isNotEmpty())
    }

    private fun edgeAt(fontScale: Float): Edge {
        var edge = Edge(isVisible = false, contrast = 1f)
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
            val pixels = onRoot().captureToImage().toPixelMap()
            val label =
                onAllNodesWithText("Refresh", useUnmergedTree = true).fetchSemanticsNodes().firstOrNull()?.boundsInRoot
            val low = pixels.height - EDGE..<pixels.height
            edge =
                Edge(
                    isVisible = low.any { pixels[pixels.width / 2, it].luminance() > DARK },
                    contrast = label?.let { pixels.contrastIn(it) } ?: 1f,
                )
        }
        return edge
    }

    private fun PixelMap.contrastIn(label: Rect): Float {
        val row =
            label.center.y
                .toInt()
                .coerceAtMost(height - 1)
        val middle =
            label.center.x
                .toInt()
                .coerceAtLeast(LETTERS)
                .let { it - LETTERS..it + LETTERS }
        val light = middle.map { this[it, row].luminance() }
        return (light.max() + GLARE) / (light.min() + GLARE)
    }

    private data class Edge(
        val isVisible: Boolean,
        val contrast: Float,
    )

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
