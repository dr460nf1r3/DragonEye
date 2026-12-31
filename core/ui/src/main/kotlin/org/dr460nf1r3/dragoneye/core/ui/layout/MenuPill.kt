package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainWidth
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/**
 * The button of a [BarMenu]. It looks like the pill of the actions. The menu ends below the end of the [actions].
 * A long text gives way until only a small part of it is left, see [leaving].
 */
@Composable
internal fun MenuPill(
    content: BarMenu,
    actions: BarEnd,
    modifier: Modifier = Modifier,
) {
    val spacing = MaterialTheme.spacing
    val below = belowAnchor()
    val position = remember(below, actions) { BelowBarEnd(below, actions) }
    PositionedMenu(content.menu, position, modifier) { _, onOpenChange ->
        ActionPill {
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing.iconGap),
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .clickable(onClickLabel = content.clickLabel, role = Role.Button) { onOpenChange(true) }
                        .minimumInteractiveComponentSize()
                        .padding(horizontal = spacing.cardPadding),
            ) {
                Text(
                    text = content.text,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false).then(ShrinkingText),
                )
                Icon(
                    painter = painterResource(R.drawable.ui_expand),
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.IconSize),
                )
            }
        }
    }
}

/** The width that is left of a [MenuPill] with a long text if the bar has no space for it. */
@Composable
@ReadOnlyComposable
internal fun smallestMenuPill(): Dp {
    val spacing = MaterialTheme.spacing
    return MinTextWidth + spacing.iconGap + ButtonDefaults.IconSize + spacing.cardPadding * 2
}

/** Leaves this [space] to the title, but never makes the element smaller than its minimum. */
internal fun Modifier.leaving(space: Dp): Modifier =
    layout { measurable, constraints ->
        val rest = constraints.maxWidth - space.roundToPx()
        val width = maxOf(a = rest, b = measurable.minIntrinsicWidth(constraints.maxHeight))
        val element = measurable.measure(constraints.copy(minWidth = 0, maxWidth = constraints.constrainWidth(width)))
        layout(width = element.width, height = element.height) { element.placeRelative(x = 0, y = 0) }
    }
