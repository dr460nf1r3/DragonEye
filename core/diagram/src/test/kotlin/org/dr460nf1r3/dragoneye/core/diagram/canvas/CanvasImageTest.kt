package org.dr460nf1r3.dragoneye.core.diagram.canvas

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasElement.Image.Fit
import org.dr460nf1r3.dragoneye.core.diagram.SampleFiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CanvasImageTest {
    private val element = Rect(Offset(x = 10f, y = 20f), Size(width = 100f, height = 50f))

    @Test
    fun `an image fits its element as in a browser`() {
        val sizes = Fit.entries.associateWith { placeOf(it, Size(width = 40f, height = 40f), element) }

        assertEquals(Rect(Offset(x = 10f, y = 20f), Size(50f, 50f)), sizes[Fit.CONTAIN])
        assertEquals(Rect(Offset(x = 10f, y = 20f), Size(100f, 100f)), sizes[Fit.COVER])
        assertEquals(Rect(Offset(x = 10f, y = 20f), Size(40f, 40f)), sizes[Fit.ORIGINAL])
        assertEquals(Rect(Offset(x = 10f, y = 20f), Size(40f, 40f)), sizes[Fit.TILE])
        assertEquals(element, sizes[Fit.FILL])
    }

    @Test
    fun `a large image has fewer pixels in the memory, and its size stays the same`() {
        val image = imageOf(png(width = 2_000, height = 1_000), space = Size(width = 100f, height = 50f))

        assertEquals(Size(width = 2_000f, height = 1_000f), image?.size)
        assertEquals(500, image?.run { pixels.width })
    }

    @Test
    fun `a small image keeps its pixels`() {
        assertEquals(30, imageOf(png(width = 30, height = 20), Size(width = 100f, height = 50f))?.run { pixels.width })
    }

    @Test
    fun `an image with too many pixels or without any is not decoded`() {
        assertNull(imageOf(png(width = 4_097, height = 1), Size(width = 10f, height = 10f)))
        assertNull(imageOf("<svg/>".toByteArray(), Size(width = 10f, height = 10f)))
    }

    @Test
    fun `only the images of the profile are asked for`() =
        runTest {
            val asked = mutableListOf<String>()
            val files =
                SampleFiles(images = mapOf("img/bg/a.png" to png(width = 4, height = 4)), onRequest = asked::add)
            val sources = listOf("img/bg/a.png", "https://images.example.com/a.png", "img/bg/gone.png", "")

            val images = files.images(sources.associateWith { Size(width = 10f, height = 10f) })

            assertEquals(setOf("img/bg/a.png"), images.keys)
            assertEquals(listOf("img/bg/a.png", "img/bg/gone.png"), asked)
        }
}

internal fun png(
    width: Int,
    height: Int,
    color: (Int, Int) -> Int = { x, y -> if ((x / 8 + y / 8) % 2 == 0) 0xFF3366CC.toInt() else 0xFFFFCC66.toInt() },
): ByteArray {
    val pixels = IntArray(width * height) { color(it % width, it / width) }
    val bytes = ByteArrayOutputStream()
    Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, bytes)
    return bytes.toByteArray()
}
