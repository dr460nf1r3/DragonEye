package org.dr460nf1r3.dragoneye.feature.dashboards.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.leastColumnWidth

/** Says how many samples fit next to each other: one for each pixel, or one for each column of the [content]. */
@Composable
internal fun Modifier.onSpaceChanged(
    content: PanelContent,
    onChange: (Int) -> Unit,
): Modifier {
    val density = LocalDensity.current
    val column = content.leastColumnWidth?.let { it * density.density } ?: 1f
    return onSizeChanged { onChange((it.width / column).toInt()) }
}
