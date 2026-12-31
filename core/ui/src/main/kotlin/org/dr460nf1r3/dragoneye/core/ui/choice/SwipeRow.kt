package org.dr460nf1r3.dragoneye.core.ui.choice

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

// A shorter way is easy to make by accident while the list scrolls.
private const val SWIPE_SHARE = 0.4f

/** What a swipe does. The [container] is a container colour of the theme, because its text has the matching colour. */
public data class SwipeAction(
    public val label: String,
    @DrawableRes public val icon: Int,
    public val container: Color,
    public val onSwipe: () -> Unit,
)

/**
 * A row with an action for a swipe in one or both directions. TalkBack has the same actions while the row [isEnabled].
 *
 * The [content] gives its modifier to the row. After a swipe the row stays away until the caller resets the [state].
 */
@Composable
public fun SwipeRow(
    shape: Shape,
    toStart: SwipeAction,
    toEnd: SwipeAction?,
    modifier: Modifier = Modifier,
    state: SwipeToDismissBoxState = rememberSwipeState(),
    isEnabled: Boolean = true,
    content: @Composable (Modifier) -> Unit,
) {
    val currentToStart by rememberUpdatedState(toStart)
    val currentToEnd by rememberUpdatedState(toEnd)
    val onDismiss =
        remember {
            { direction: SwipeToDismissBoxValue ->
                val action = currentToEnd.takeIf { direction == SwipeToDismissBoxValue.StartToEnd } ?: currentToStart
                action.onSwipe()
            }
        }
    SwipeToDismissBox(
        state = state,
        backgroundContent = {
            when (state.dismissDirection) {
                SwipeToDismissBoxValue.StartToEnd -> toEnd?.let { SwipeBackground(it, Alignment.Start) }
                SwipeToDismissBoxValue.EndToStart -> SwipeBackground(toStart, Alignment.End)
                SwipeToDismissBoxValue.Settled -> Unit
            }
        },
        enableDismissFromStartToEnd = toEnd != null,
        gesturesEnabled = isEnabled,
        onDismiss = onDismiss,
        modifier = modifier.clip(shape),
    ) {
        val actions = listOfNotNull(toEnd, toStart).takeIf { isEnabled }.orEmpty()
        content(Modifier.semantics { customActions = actions.map { it.forTalkBack() } })
    }
}

/** Not saved, because an undo would then bring a row back as one that is already swiped away. */
@Composable
public fun rememberSwipeState(): SwipeToDismissBoxState =
    remember { SwipeToDismissBoxState(SwipeToDismissBoxValue.Settled) { it * SWIPE_SHARE } }

private fun SwipeAction.forTalkBack() =
    CustomAccessibilityAction(label) {
        onSwipe()
        true
    }

@Composable
private fun SwipeBackground(
    action: SwipeAction,
    side: Alignment.Horizontal,
) {
    val color = contentColorFor(action.container)
    Row(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.iconGap, side),
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxSize()
                .background(action.container)
                .padding(horizontal = MaterialTheme.spacing.cardPadding),
    ) {
        Icon(painterResource(action.icon), contentDescription = null, tint = color)
        Text(action.label, style = MaterialTheme.typography.labelLargeEmphasized, color = color)
    }
}
