package org.dr460nf1r3.dragoneye.feature.alerts.list

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.button.BarTextButton
import org.dr460nf1r3.dragoneye.core.ui.layout.FloatingBar
import org.dr460nf1r3.dragoneye.core.ui.theme.isFontLarge
import org.dr460nf1r3.dragoneye.feature.alerts.R
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionEvent
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionState
import org.dr460nf1r3.dragoneye.feature.alerts.action.AlertAction
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

/** The actions for the selected alerts, which wait while one of these alerts still has an action. */
@Composable
internal fun SelectionToolbar(
    state: AlertListState.Content,
    running: ActionState,
    onEvent: (ActionEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selected = state.selected
    val open = selected.open
    val isIdle = !selected.isRunning(running)
    FloatingBar(modifier, isAboveRows = true) {
        Action(
            text = R.string.alerts_acknowledge,
            icon = Icons.drawable.ui_done,
            isEnabled = isIdle && open.isNotEmpty(),
            onClick = {
                onEvent(ActionEvent.StartEach(open.map { it.profile to AlertAction.Acknowledge(it.alerts) }))
            },
        )
        Action(
            text = R.string.alerts_silence,
            icon = R.drawable.alerts_silence,
            isEnabled = isIdle,
            onClick = { onEvent(ActionEvent.ChooseSilenceOfEach(selected)) },
        )
    }
}

// The longest name only fits in the largest font without the icons.
@Composable
private fun RowScope.Action(
    @StringRes text: Int,
    @DrawableRes icon: Int,
    isEnabled: Boolean,
    onClick: () -> Unit,
) {
    BarTextButton(
        text = stringResource(text),
        onClick = onClick,
        isEnabled = isEnabled,
        icon = icon.takeUnless { isFontLarge },
        modifier = Modifier.weight(1f, fill = false).align(Alignment.CenterVertically),
    )
}
