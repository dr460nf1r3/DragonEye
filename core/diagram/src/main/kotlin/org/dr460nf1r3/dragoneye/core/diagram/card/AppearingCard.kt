package org.dr460nf1r3.dragoneye.core.diagram.card

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import org.dr460nf1r3.dragoneye.core.chart.panel.heightAtMost

private const val CARD_SHARE = 0.4f

/** The [card] of the selected element below a drawing. The [element] stays visible while its card closes. */
@Composable
internal fun <T : Any> ColumnScope.AppearingCard(
    element: T?,
    modifier: Modifier = Modifier,
    card: @Composable (T) -> Unit,
) {
    var last by remember { mutableStateOf(element) }
    if (element != null) last = element
    val motion = MaterialTheme.motionScheme
    AnimatedVisibility(
        visible = element != null,
        enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
        exit = shrinkVertically(motion.defaultSpatialSpec()) + fadeOut(motion.defaultEffectsSpec()),
        modifier = modifier.heightAtMost(CARD_SHARE),
    ) {
        Box { last?.let { card(it) } }
    }
}
