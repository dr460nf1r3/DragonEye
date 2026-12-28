package org.dr460nf1r3.dragoneye.feature.settings.offline

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.kept.ProfileOffline
import org.dr460nf1r3.dragoneye.core.ui.choice.SwitchRow
import org.dr460nf1r3.dragoneye.core.ui.choice.rowColors
import org.dr460nf1r3.dragoneye.core.ui.layout.Section
import org.dr460nf1r3.dragoneye.feature.settings.R

private const val ROWS = 3

/** The refresh in the background of one profile. The two conditions only have a meaning while it is on. */
@Composable
internal fun RefreshSection(
    refresh: BackgroundRefresh,
    onChange: ((ProfileOffline) -> ProfileOffline) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isChoosing by rememberSaveable { mutableStateOf(false) }
    val choices = refresh.choices
    val isOn = refresh.isPossible && choices.interval != null
    Section(stringResource(R.string.settings_refresh), modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            SegmentedListItem(
                onClick = { isChoosing = true },
                shapes = ListItemDefaults.segmentedShapes(index = 0, count = if (isOn) ROWS else 1),
                enabled = refresh.isPossible,
                colors = rowColors(),
                supportingContent = { Text(refresh.interval().text()) },
            ) {
                Text(stringResource(R.string.settings_refresh_dashboards))
            }
            if (isOn) Conditions(choices, onChange)
        }
        refresh.status()?.let { Text(text = it, style = MaterialTheme.typography.bodyMedium) }
    }
    if (isChoosing) {
        IntervalSheet(
            chosen = choices.interval,
            onChoose = { interval ->
                isChoosing = false
                onChange { it.copy(interval = interval) }
            },
            onDismiss = { isChoosing = false },
        )
    }
}

@Composable
private fun Conditions(
    choices: ProfileOffline,
    onChange: ((ProfileOffline) -> ProfileOffline) -> Unit,
) {
    SwitchRow(
        name = stringResource(R.string.settings_refresh_unmetered),
        hint = stringResource(R.string.settings_refresh_unmetered_hint),
        isOn = choices.isUnmeteredOnly,
        onChange = { isOnly -> onChange { it.copy(isUnmeteredOnly = isOnly) } },
        shapes = ListItemDefaults.segmentedShapes(index = 1, count = ROWS),
    )
    SwitchRow(
        name = stringResource(R.string.settings_refresh_charging),
        hint = stringResource(R.string.settings_refresh_charging_hint),
        isOn = choices.isChargingOnly,
        onChange = { isOnly -> onChange { it.copy(isChargingOnly = isOnly) } },
        shapes = ListItemDefaults.segmentedShapes(index = 2, count = ROWS),
    )
}
