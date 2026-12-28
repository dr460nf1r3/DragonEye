package org.dr460nf1r3.dragoneye.core.diagram.plane

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center

private const val SMALLEST = 1e-3f

/** The place on the screen where a plane is visible. Its [content] stays inside of the [margin], which is in pixels. */
@Immutable
internal class PlaneWindow(
    private val content: Rect,
    private val size: Size,
    private val margin: Float,
    val scales: PlaneScales,
) {
    private val space = Size(width = innerOf(size.width), height = innerOf(size.height))

    /** Shows all content. */
    val fit: PlaneView = viewOf(content, scales.largestFit)

    /** Shows all of a [part], but not larger than the [largest] scale. */
    fun viewOf(
        part: Rect,
        largest: Float,
    ): PlaneView =
        PlaneView(
            center = part.center,
            scale =
                minOf(
                    a = space.width / part.width.coerceAtLeast(SMALLEST),
                    b = space.height / part.height.coerceAtLeast(SMALLEST),
                    c = largest,
                ),
        )

    fun toScreen(
        point: Offset,
        view: PlaneView,
    ): Offset = (point - view.center) * view.scale + size.center

    fun toPlane(
        point: Offset,
        view: PlaneView,
    ): Offset = (point - size.center) / view.scale + view.center

    fun visible(view: PlaneView): Rect =
        Rect(
            topLeft = toPlane(Offset.Zero, view),
            bottomRight = toPlane(Offset(x = size.width, y = size.height), view),
        )

    /** Makes the content [factor] times larger, and the point below the [focus] stays there. */
    fun zoomed(
        view: PlaneView,
        factor: Float,
        focus: Offset,
    ): PlaneView {
        val scale = limited(view.scale * factor)
        return limited(PlaneView(center = toPlane(focus, view) - (focus - size.center) / scale, scale = scale))
    }

    /** Moves the content by a [distance] on the screen. */
    fun moved(
        view: PlaneView,
        distance: Offset,
    ): PlaneView = limited(view.copy(center = view.center - distance / view.scale))

    /** The nearest view that does not lose the content and that has a scale between the limits. */
    fun limited(view: PlaneView): PlaneView {
        val scale = limited(view.scale)
        val center =
            Offset(
                x = middleOf(content.left..content.right, half = space.width / scale / 2, wanted = view.center.x),
                y = middleOf(content.top..content.bottom, half = space.height / scale / 2, wanted = view.center.y),
            )
        return PlaneView(center = center, scale = scale)
    }

    private fun limited(scale: Float) =
        scale.coerceIn(minimumValue = fit.scale, maximumValue = maxOf(a = fit.scale, b = scales.largest))

    private fun innerOf(length: Float) = (length - 2 * margin).coerceAtLeast(1f)

    private fun middleOf(
        edges: ClosedFloatingPointRange<Float>,
        half: Float,
        wanted: Float,
    ): Float {
        val first = edges.start + half
        val last = edges.endInclusive - half
        return if (first <
            last
        ) {
            wanted.coerceIn(minimumValue = first, maximumValue = last)
        } else {
            (edges.start + edges.endInclusive) / 2
        }
    }
}
