package org.dr460nf1r3.dragoneye.core.diagram.plane

import androidx.compose.animation.core.AnimationVector3D
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.TwoWayConverter
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.calculateTargetValue
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Velocity
import kotlin.math.exp
import kotlin.math.ln

private const val MARGIN = 8f
private const val STEP = 0.25f
private const val ZOOM = 2f

/** One unit of a plane is then one dp, so its texts have their own size. */
internal const val READING_SCALE = 1f

// A touch rarely ends at exactly the limit.
private const val NEARLY = 0.99f

private val VIEW_CONVERTER =
    TwoWayConverter<PlaneView, AnimationVector3D>(
        convertToVector = { AnimationVector3D(v1 = it.center.x, v2 = it.center.y, v3 = ln(it.scale)) },
        convertFromVector = { PlaneView(Offset(x = it.v1, y = it.v2), exp(it.v3)) },
    )

/** Which part of a plane is on the screen. Until the user moves it, the plane shows the start of its scene. */
@Stable
internal class PlaneState(
    moved: PlaneView? = null,
) {
    private var moved by mutableStateOf(moved)
    private var content by mutableStateOf(Content())
    var size by mutableStateOf(Size.Zero)

    private var targetOfMovement: PlaneView? = null

    val window by derivedStateOf {
        PlaneWindow(
            content = content.bounds,
            size = size,
            margin = MARGIN * content.density,
            scales =
                content.scales.run {
                    PlaneScales(largestFit = largestFit * content.density, largest = largest * content.density)
                },
        )
    }
    private val first: PlaneView
        get() = content.start?.run { window.limited(window.viewOf(space, largest * content.density)) } ?: window.fit

    val view: PlaneView get() = moved?.let(window::limited) ?: first

    /** Whether the plane shows another part than all elements. */
    val isMoved: Boolean by derivedStateOf { view != window.fit }
    val place: PlanePlace get() = PlanePlace(view, window, content.density)

    /** The place that the user chose stays, also if the elements are others. */
    fun show(
        scene: DiagramScene,
        density: Density,
    ) {
        content = Content(bounds = scene.bounds, scales = scene.scales, start = scene.start, screen = density)
    }

    /** Forgets the movement that a touch stopped. */
    fun rest() {
        targetOfMovement = null
    }

    /** Follows two fingers with the [zoom] around the [focus], and then the [distance] of all fingers. */
    fun transform(
        focus: Offset,
        distance: Offset,
        zoom: Float,
    ) {
        moved = window.moved(window.zoomed(view, zoom, focus), distance)
    }

    suspend fun fling(
        velocity: Velocity,
        spec: FiniteAnimationSpec<PlaneView>,
    ) {
        val speed = Offset(x = velocity.x, y = velocity.y)
        val way =
            exponentialDecay<Offset>()
                .calculateTargetValue(
                    typeConverter = Offset.VectorConverter,
                    initialValue = Offset.Zero,
                    initialVelocity = speed,
                )
        move(
            target = window.moved(view, way),
            spec = spec,
            speed = PlaneView(center = -speed / view.scale, scale = 1f),
        )
    }

    /** Makes the place at the [focus] larger. From the largest view, it shows all elements again. */
    suspend fun zoomIn(
        focus: Offset,
        spec: FiniteAnimationSpec<PlaneView>,
    ) {
        val isLargest = view.scale >= window.scales.largest * NEARLY
        if (isLargest) showAll(spec) else move(window.zoomed(view, ZOOM, focus), spec)
    }

    /** Moves an [area] to the middle, and makes it large enough to read it. */
    suspend fun visit(
        area: PlaneArea,
        spec: FiniteAnimationSpec<PlaneView>,
    ) {
        val scale = maxOf(a = view.scale, b = READING_SCALE * content.screen.run { density * fontScale })
        move(window.limited(PlaneView(area.middle, scale)), spec)
    }

    suspend fun perform(
        command: PlaneCommand,
        spec: FiniteAnimationSpec<PlaneView>,
    ) {
        val middle = size.center
        val start = targetOfMovement ?: view
        when (command) {
            PlaneCommand.ZOOM_IN -> move(window.zoomed(start, ZOOM, middle), spec)
            PlaneCommand.ZOOM_OUT -> move(window.zoomed(start, 1 / ZOOM, middle), spec)
            PlaneCommand.SHOW_ALL -> showAll(spec)
            PlaneCommand.LEFT -> step(start, Offset(x = STEP, y = 0f), spec)
            PlaneCommand.RIGHT -> step(start, Offset(x = -STEP, y = 0f), spec)
            PlaneCommand.UP -> step(start, Offset(x = 0f, y = STEP), spec)
            PlaneCommand.DOWN -> step(start, Offset(x = 0f, y = -STEP), spec)
        }
    }

    private suspend fun step(
        start: PlaneView,
        share: Offset,
        spec: FiniteAnimationSpec<PlaneView>,
    ) {
        move(window.moved(start, Offset(x = share.x * size.width, y = share.y * size.height)), spec)
    }

    private suspend fun showAll(spec: FiniteAnimationSpec<PlaneView>) {
        move(window.fit, spec)
        if (content.start == null) moved = null
    }

    private suspend fun move(
        target: PlaneView,
        spec: FiniteAnimationSpec<PlaneView>,
        speed: PlaneView = PlaneView(Offset.Zero, scale = 1f),
    ) {
        targetOfMovement = target
        animate(
            typeConverter = VIEW_CONVERTER,
            initialValue = view,
            targetValue = target,
            initialVelocity = speed,
            animationSpec = spec,
        ) { value, _ -> moved = window.limited(value) }
        rest()
    }

    private data class Content(
        val bounds: Rect = Rect.Zero,
        val scales: PlaneScales = PlaneScales(largestFit = 1f, largest = 1f),
        val start: PlaneStart? = null,
        val screen: Density = Density(1f),
    ) {
        val density: Float get() = screen.density
    }

    companion object {
        val Saver =
            Saver<PlaneState, FloatArray>(
                save = { state -> state.moved?.run { floatArrayOf(center.x, center.y, scale) } ?: floatArrayOf() },
                restore = { saved ->
                    PlaneState(
                        if (saved.isEmpty()) null else PlaneView(Offset(x = saved[0], y = saved[1]), saved.last()),
                    )
                },
            )
    }
}
