package org.dr460nf1r3.dragoneye.core.variableview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipLabel
import org.dr460nf1r3.dragoneye.core.ui.layout.MaxChipWidth
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

private val INNER_CORNER = CornerSize(4.dp)
private val ROUND_CORNER = CornerSize(50)
private val START =
    RoundedCornerShape(
        topStart = ROUND_CORNER,
        topEnd = INNER_CORNER,
        bottomEnd = INNER_CORNER,
        bottomStart = ROUND_CORNER,
    )
private val END =
    RoundedCornerShape(
        topStart = INNER_CORNER,
        topEnd = ROUND_CORNER,
        bottomEnd = ROUND_CORNER,
        bottomStart = INNER_CORNER,
    )
private val TARGET = 48.dp

/** A chip in two parts, as a split button has them. The icon in a usual chip is too small for a finger. */
@Composable
internal fun RemovableChip(
    text: String,
    removal: String,
    disabledReason: String?,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        modifier = modifier.height(IntrinsicSize.Min).widthIn(max = MaxChipWidth),
    ) {
        Part(
            disabledReason = disabledReason,
            shape = START,
            onClick = onOpen,
            modifier = Modifier.weight(1f, fill = false),
        ) {
            ProvideTextStyle(MaterialTheme.typography.labelLarge) {
                Box(Modifier.padding(PaddingValues(horizontal = MaterialTheme.spacing.chipPadding))) { ChipLabel(text) }
            }
        }
        Part(disabledReason = disabledReason, shape = END, onClick = onRemove, modifier = Modifier.width(TARGET)) {
            Icon(painterResource(Icons.drawable.ui_clear), removal, Modifier.size(AssistChipDefaults.IconSize))
        }
    }
}

@Composable
private fun Part(
    disabledReason: String?,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = disabledReason == null,
        shape = shape,
        color = colors.tertiaryContainer,
        contentColor = colors.onTertiaryContainer,
        modifier = modifier.fillMaxHeight().described(disabledReason),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.heightIn(min = AssistChipDefaults.Height)) {
            content()
        }
    }
}
