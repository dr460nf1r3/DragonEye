package org.dr460nf1r3.dragoneye.feature.dashboards.component

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.feature.dashboards.R

/** The [title] is the one of the dashboard, because a screen reader reads each button of the list on its own. */
@Composable
internal fun StarButton(
    title: String,
    isStarred: Boolean,
    onStar: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    IconToggleButton(
        checked = isStarred,
        onCheckedChange = { isChecked ->
            haptics.performHapticFeedback(if (isChecked) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
            onStar(isChecked)
        },
        shapes = IconButtonDefaults.toggleableShapes(),
        modifier = modifier,
    ) {
        Icon(
            painter = painterResource(if (isStarred) R.drawable.dashboards_star_filled else R.drawable.dashboards_star),
            contentDescription = stringResource(R.string.dashboards_star, title),
        )
    }
}
