package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val BAR = "bar"
private const val PAGE = "page"
private const val MANY = 40

/** The colour that a user sees behind the title. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp")
class BarScrollTest {
    @get:Rule
    val compose = createComposeRule()

    private var rows by mutableIntStateOf(MANY)
    private var isLoaded by mutableStateOf(true)
    private var refreshes = 0
    private var atTop = Color.Unspecified
    private var overContent = Color.Unspecified

    @Test
    fun `a pull that refreshes keeps the colour`() {
        show()

        swipe { pull(distance = 350f) }

        assertEquals(1, refreshes)
        assertEquals(atTop, barColor())
    }

    @Test
    fun `a pull that is too short keeps the colour`() {
        show()

        swipe { pull(distance = 60f) }

        assertEquals(0, refreshes)
        assertEquals(atTop, barColor())
    }

    @Test
    fun `the bar has another colour while content is behind it`() {
        show()

        swipe { swipeUp() }
        assertEquals(overContent, barColor())

        repeat(3) { swipe { swipeDown(startY = centerY) } }
        assertEquals(atTop, barColor())
    }

    @Test
    fun `the colour goes back when the content becomes shorter than the page`() {
        show()
        swipe { swipeUp() }

        rows = 2

        assertEquals(atTop, barColor())
    }

    @Test
    fun `the colour goes back when the content is gone`() {
        show()
        swipe { swipeUp() }

        isLoaded = false

        assertEquals(atTop, barColor())
    }

    private fun TouchInjectionScope.pull(distance: Float) {
        down(center)
        repeat(10) { moveBy(Offset(x = 0f, y = distance / 10)) }
        advanceEventTime(500)
        up()
    }

    private fun swipe(gesture: TouchInjectionScope.() -> Unit) {
        compose.onNodeWithTag(PAGE).performTouchInput(gesture)
        compose.waitForIdle()
    }

    private fun barColor(): Color {
        val pixels = compose.onNodeWithTag(BAR).captureToImage().toPixelMap()
        return pixels[pixels.width / 2, pixels.height - 1]
    }

    private fun show() =
        compose.setContent {
            Themed {
                atTop = MaterialTheme.colorScheme.surface
                overContent = MaterialTheme.colorScheme.surfaceContainer
                val scroll = rememberBarScroll()
                Scaffold(
                    topBar = { ScreenTopBar(title = "Alerts", modifier = Modifier.testTag(BAR), scroll = scroll) },
                    modifier = Modifier.barScroll(scroll),
                ) { insets ->
                    if (isLoaded) {
                        RefreshList(
                            isRefreshing = false,
                            onRefresh = { refreshes++ },
                            insets = insets,
                            modifier = Modifier.testTag(PAGE),
                        ) {
                            items(rows) { Text("Alert $it", Modifier.fillMaxWidth().height(48.dp)) }
                        }
                    }
                }
            }
        }
}
