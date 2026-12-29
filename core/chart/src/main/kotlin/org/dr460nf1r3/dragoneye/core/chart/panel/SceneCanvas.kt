package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.DrawScope

/** A canvas whose [scene] is made once for a size. An animation then only draws it again, without new objects. */
@Composable
internal fun <T> SceneCanvas(
    scene: CacheDrawScope.() -> T,
    draw: DrawScope.(T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Spacer(
        modifier.drawWithCache {
            val made = scene()
            onDrawBehind { draw(made) }
        },
    )
}
