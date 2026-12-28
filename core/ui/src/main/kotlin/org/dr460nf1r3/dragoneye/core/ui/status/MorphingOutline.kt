package org.dr460nf1r3.dragoneye.core.ui.status

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon

/** The outline between the polygon before the last change and the current one. */
internal class MorphingOutline(
    start: RoundedPolygon,
) {
    private val progress = Animatable(1f)
    private var target = start
    private var morph by mutableStateOf(Morph(start = start, end = start))

    suspend fun morphTo(
        polygon: RoundedPolygon,
        spec: FiniteAnimationSpec<Float>,
    ) {
        if (polygon != target) {
            progress.snapTo(0f)
            morph = Morph(start = target, end = polygon)
            target = polygon
            progress.animateTo(1f, spec)
        }
    }

    fun pathFor(size: Size): Path = morph.toPath(progress.value).scaledTo(size)
}

/** The polygons have a size of one, so the path only needs a scale. */
internal fun Path.scaledTo(size: Size): Path {
    transform(Matrix().apply { scale(x = size.width, y = size.height) })
    return this
}

@Composable
internal fun rememberMorphingOutline(polygon: RoundedPolygon): MorphingOutline {
    val outline = remember { MorphingOutline(polygon) }
    val spec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    LaunchedEffect(outline, polygon) { outline.morphTo(polygon, spec) }
    return outline
}
