package org.dr460nf1r3.dragoneye.core.diagram.canvas

import android.graphics.BitmapFactory
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasElement.Image.Fit
import org.dr460nf1r3.dragoneye.core.diagram.PanelFiles
import org.dr460nf1r3.dragoneye.core.model.Outcome
import kotlin.time.Duration.Companion.seconds

private const val MOST_PIXELS = 4096
private const val PIXELS_PER_UNIT = 4f
private val PATIENCE = 10.seconds

/** The [pixels] can be fewer than the ones of the file, which has the [size]. */
@Immutable
internal class CanvasImage(
    val pixels: ImageBitmap,
    val size: Size,
) {
    /** Draws the image into the [area] of the screen, which is the one of its file or of its first tile. */
    fun DrawScope.drawImage(
        fit: Fit,
        area: Rect,
    ) {
        val space = size
        withTransform({
            translate(left = area.left, top = area.top)
            scale(scaleX = area.width / pixels.width, scaleY = area.height / pixels.height, pivot = Offset.Zero)
        }) {
            if (fit == Fit.TILE) {
                val brush = ShaderBrush(ImageShader(pixels, TileMode.Repeated, TileMode.Repeated))
                drawRect(brush, size = Size(width = space.width * pixels.width, height = space.height * pixels.height))
            } else {
                drawImage(pixels)
            }
        }
    }
}

/** The images that exist, by the path of their files. The space of the element limits how many pixels are kept. */
internal suspend fun PanelFiles.images(sources: Map<String, Size>): Map<String, CanvasImage> =
    coroutineScope {
        sources
            .filterKeys { it.isNotEmpty() && foreignHostOf(it) == null }
            .map { (path, space) -> async { image(path, space)?.let { path to it } } }
            .awaitAll()
            .filterNotNull()
            .toMap()
    }

private suspend fun PanelFiles.image(
    path: String,
    space: Size,
): CanvasImage? = (withTimeoutOrNull(PATIENCE) { image(path) } as? Outcome.Success)?.let { imageOf(it.value, space) }

/** Null for a file that is no image of pixels, or that has too many of them. */
internal fun imageOf(
    bytes: ByteArray,
    space: Size,
): CanvasImage? {
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    if (options.outWidth !in 1..MOST_PIXELS || options.outHeight !in 1..MOST_PIXELS) return null
    val size = Size(width = options.outWidth.toFloat(), height = options.outHeight.toFloat())
    val wanted = space * PIXELS_PER_UNIT
    options.inJustDecodeBounds = false
    options.inSampleSize =
        minOf(a = size.width / wanted.width, b = size.height / wanted.height).toInt().takeHighestOneBit()
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)?.let { CanvasImage(it.asImageBitmap(), size) }
}

/** A browser puts an image at the top left of its element. */
internal fun placeOf(
    fit: Fit,
    image: Size,
    element: Rect,
): Rect {
    val across = element.width / image.width
    val down = element.height / image.height
    val size =
        when (fit) {
            Fit.CONTAIN -> image * minOf(a = across, b = down)
            Fit.COVER -> image * maxOf(a = across, b = down)
            Fit.ORIGINAL, Fit.TILE -> image
            Fit.FILL -> element.size
        }
    return Rect(element.topLeft, size)
}
