package org.dr460nf1r3.dragoneye.core.ui.choice

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.dr460nf1r3.dragoneye.core.ui.R

internal const val ALERT = "Swap is filling up"
internal const val ACKNOWLEDGE = "Acknowledge"
internal const val SILENCE = "Silence"

@Composable
internal fun SwipeSample(
    onSwipe: (String) -> Unit,
    modifier: Modifier = Modifier,
    hasEndAction: Boolean = true,
    isEnabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    val shapes = singleRowShapes()
    SwipeRow(
        shape = shapes.shape,
        toStart = SwipeAction(SILENCE, R.drawable.ui_clear, colors.tertiaryContainer) { onSwipe(SILENCE) },
        toEnd =
            SwipeAction(ACKNOWLEDGE, R.drawable.ui_done, colors.primaryContainer) { onSwipe(ACKNOWLEDGE) }
                .takeIf { hasEndAction },
        isEnabled = isEnabled,
        modifier = modifier,
    ) { rowModifier ->
        ListRow(onClick = {}, shapes = shapes, modifier = rowModifier) { Text(ALERT) }
    }
}
