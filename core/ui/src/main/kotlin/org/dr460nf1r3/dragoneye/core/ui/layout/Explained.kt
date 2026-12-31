package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.material3.RichTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch

/** Shows the [text] below the [anchor] until the user taps somewhere. With [isOnTouch], a long touch shows it too. */
@Composable
internal fun Explained(
    text: String,
    isOnTouch: Boolean = true,
    anchor: @Composable (show: () -> Unit) -> Unit,
) {
    val tooltip = rememberTooltipState(isPersistent = true)
    val scope = rememberCoroutineScope()
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Below),
        tooltip = { RichTooltip { Text(text) } },
        state = tooltip,
        enableUserInput = isOnTouch,
    ) {
        anchor { scope.launch { tooltip.show() } }
    }
}
