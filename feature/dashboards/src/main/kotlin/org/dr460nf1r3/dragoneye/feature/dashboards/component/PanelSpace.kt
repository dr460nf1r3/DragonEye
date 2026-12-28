package org.dr460nf1r3.dragoneye.feature.dashboards.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.leastColumnWidth

/**
 * Gives the number of samples that fit next to each other, and the width in dp. There is a sample for each pixel,
 * or for each column of the [content].
 */
@Composable
internal fun Modifier.onSpaceChanged(
    content: PanelContent,
    onChange: (samples: Int, width: Int) -> Unit,
): Modifier {
    val density = LocalDensity.current
    val column = content.leastColumnWidth?.let { it * density.density } ?: 1f
    return onSizeChanged { size ->
        onChange((size.width / column).toInt(), with(density) { size.width.toDp() }.value.toInt())
    }
}
