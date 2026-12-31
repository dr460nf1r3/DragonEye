package org.dr460nf1r3.dragoneye.feature.dashboards.component

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.button.ToggleIconButton
import org.dr460nf1r3.dragoneye.core.ui.layout.BarAction
import org.dr460nf1r3.dragoneye.feature.dashboards.R

/** The [title] is the one of the dashboard, because a screen reader reads each button of the list on its own. */
@Composable
internal fun StarButton(
    title: String,
    isStarred: Boolean,
    onStar: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    ToggleIconButton(
        icon = starIcon(isStarred),
        description = stringResource(R.string.dashboards_star, title),
        isOn = isStarred,
        onChange = onStar,
        modifier = modifier,
    )
}

@Composable
@ReadOnlyComposable
internal fun starAction(
    title: String,
    isStarred: Boolean,
    onStar: (Boolean) -> Unit,
) = BarAction.Toggle(
    label = stringResource(R.string.dashboards_star, title),
    icon = starIcon(isStarred),
    isOn = isStarred,
    onChange = onStar,
)

@DrawableRes
private fun starIcon(isStarred: Boolean): Int =
    if (isStarred) R.drawable.dashboards_star_filled else R.drawable.dashboards_star
