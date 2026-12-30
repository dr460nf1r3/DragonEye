package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val INNER = "inner"
private const val HEADING = "heading"

/** A list in a page that can be refreshed, below a bar that hides while the page scrolls. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp")
class InnerScrollTest {
    @get:Rule
    val compose = createComposeRule()

    private val page = LazyListState()
    private val inner = LazyListState()
    private lateinit var bar: TopAppBarScrollBehavior
    private var refreshes = 0

    private val pageOffset get() = page.firstVisibleItemIndex to page.firstVisibleItemScrollOffset

    @Test
    fun `a swipe in a list with more rows moves only the list`() {
        show(rows = 40)

        swipe { swipeUp() }

        assertTrue(inner.canScrollBackward)
        assertPageStays()
    }

    @Test
    fun `a swipe beyond the last row and beyond the first one does not move the page`() {
        show(rows = 12)
        val start = scrollPage()

        repeat(5) { swipe { swipeUp() } }
        assertFalse(inner.canScrollForward)
        assertEquals(start, pageOffset to bar.state.heightOffset)

        repeat(5) { swipe { swipeDown() } }
        assertFalse(inner.canScrollBackward)
        assertEquals(start, pageOffset to bar.state.heightOffset)
        assertEquals(0, refreshes)
    }

    @Test
    fun `a pull at the first row does not refresh the page`() {
        show(rows = 40)

        swipe { swipeDown() }

        assertEquals(0, refreshes)
        assertPageStays()
    }

    @Test
    fun `a swipe in a list that shows all rows moves the page and its bar`() {
        show(rows = 3)

        swipe { swipeUp() }

        assertTrue(page.canScrollBackward)
        assertTrue("${bar.state.heightOffset}", bar.state.heightOffset < 0)
    }

    @Test
    fun `a new swipe at the end of a list that fills the screen moves the page`() {
        show(rows = 20, height = 700)

        swipe { swipeUp() }
        assertFalse(inner.canScrollForward)
        assertPageStays()

        swipe { swipeUp() }
        assertTrue(page.canScrollBackward)
    }

    @Test
    fun `a swipe beside the list moves the page and its bar`() {
        show(rows = 40)

        swipe(HEADING) { swipeUp(startY = bottom, endY = bottom - 300) }

        assertTrue(page.canScrollBackward)
        assertTrue("${bar.state.heightOffset}", bar.state.heightOffset < 0)
        assertFalse(inner.canScrollBackward)
    }

    private fun assertPageStays() {
        assertEquals(0 to 0, pageOffset)
        assertEquals(0f, bar.state.heightOffset)
    }

    // The heading stays on the screen, and the page can scroll in both directions.
    private fun scrollPage(): Pair<Pair<Int, Int>, Float> {
        swipe(HEADING) {
            down(bottomCenter)
            repeat(10) { moveBy(Offset(x = 0f, y = -10f)) }
            advanceEventTime(500)
            up()
        }
        assertTrue(page.canScrollBackward)
        return pageOffset to bar.state.heightOffset
    }

    private fun swipe(
        tag: String = INNER,
        gesture: TouchInjectionScope.() -> Unit,
    ) {
        compose.onNodeWithTag(tag).performTouchInput(gesture)
        compose.waitForIdle()
    }

    private fun show(
        rows: Int,
        height: Int = 300,
    ) = compose.setContent {
        Themed {
            bar = pageScrollBehavior(page)
            Scaffold(
                topBar = { ScreenTopBar(title = "Services", scrollBehavior = bar) },
                modifier = Modifier.nestedScroll(bar.nestedScrollConnection),
            ) { insets ->
                RefreshBox(isRefreshing = false, onRefresh = { refreshes++ }, insets = insets) {
                    LazyColumn(state = page, contentPadding = PaddingValues(16.dp)) {
                        item { Box(Modifier.testTag(HEADING).fillMaxWidth().height(200.dp)) }
                        item {
                            Box(Modifier.testTag(INNER).fillMaxWidth().height(height.dp)) {
                                InnerList(state = inner) {
                                    items(rows) { Text("Service $it", Modifier.fillMaxWidth().height(48.dp)) }
                                }
                            }
                        }
                        items(20) { Text("Panel $it", Modifier.height(100.dp)) }
                    }
                }
            }
        }
    }
}
