package org.dr460nf1r3.dragoneye.core.ui.share

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.waitForDrawn
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

private const val MOST_PIXELS = 8_192

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PictureTest {
    @get:Rule
    val compose = createComposeRule()

    private var taken: ImageBitmap? = null

    @Test
    fun `the picture grows until the last row of a list is in it`() {
        val picture = pictureOf { Rows(60) }

        assertEquals(60, picture.countOf(Color.Red))
    }

    @Test
    fun `a very long list ends at the size that a phone can draw`() {
        val picture = pictureOf { Rows(5_000) }

        assertTrue("${picture.height}", picture.height in 6_000..MOST_PIXELS)
        assertTrue(picture.countOf(Color.Red) < 5_000)
    }

    @Test
    fun `wide content gets more width and less height`() {
        val picture =
            pictureOf {
                PictureNeeds { DpSize(width = 9_000.dp, height = 9_000.dp) }
                Box(Modifier)
            }

        assertTrue("${picture.width} x ${picture.height}", maxOf(a = picture.width, b = picture.height) <= MOST_PIXELS)
        assertTrue("${picture.width} x ${picture.height}", picture.width * picture.height <= 18_000_000)
    }

    @Test
    fun `content that gets wide after it got long stays within the memory of a phone`() {
        val picture =
            pictureOf {
                val isLong = checkNotNull(LocalPictureSpace.current).size.height > PICTURE_START.height
                PictureNeeds { DpSize(width = if (isLong) 9_000.dp else 0.dp, height = 9_000.dp) }
                Box(Modifier)
            }

        assertTrue("${picture.width} x ${picture.height}", picture.width * picture.height <= 18_000_000)
    }

    @Test
    fun `the picture waits for the result of a calculation`() {
        var isRunning by mutableStateOf(true)
        show {
            PictureAwaits(isRunning)
            Box(Modifier.fillMaxSize().background(if (isRunning) Color.Blue else Color.Red))
        }
        compose.mainClock.advanceTimeBy(1_000)
        assertEquals(null, taken)

        isRunning = false
        compose.waitForDrawn("There is no picture") { taken != null }
        assertEquals(1, checkNotNull(taken).countOf(Color.Red))
    }

    private fun pictureOf(content: @Composable () -> Unit): ImageBitmap {
        show(content)
        compose.waitForDrawn("There is no picture") { taken != null }
        return checkNotNull(taken)
    }

    private fun show(content: @Composable () -> Unit) =
        compose.setContent {
            Themed { Picture(onTake = { taken = it }, header = { Box(Modifier.height(10.dp)) }, content = content) }
        }

    // The number of the areas with the colour in a line from the top to the bottom.
    private fun ImageBitmap.countOf(color: Color): Int {
        val pixels = toPixelMap(startX = width / 2, width = 1)
        val hits = (0 until height).map { pixels[0, it] == color }
        return (listOf(false) + hits).zipWithNext().count { (before, now) -> now && !before }
    }
}

@Composable
private fun Rows(count: Int) {
    val list = rememberLazyListState()
    PictureNeedsAll(list)
    LazyColumn(state = list) {
        items(count) {
            Box(Modifier.fillMaxWidth().height(20.dp).background(Color.White)) {
                Box(Modifier.fillMaxWidth().height(10.dp).background(Color.Red))
            }
        }
    }
}
