package org.dr460nf1r3.dragoneye.feature.notifications.rules

import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import org.dr460nf1r3.dragoneye.core.notify.SilenceRule
import org.dr460nf1r3.dragoneye.core.ui.choice.SwitchRow
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.layout.Section
import org.dr460nf1r3.dragoneye.feature.notifications.R

private const val ROWS = 3
private const val HOUR = 60
private val LEADS = listOf(5, 15, 30, HOUR)

/** The time and the creators are only there while the notification is on. */
@Composable
internal fun SilenceSection(
    rule: SilenceRule,
    onChange: ((SilenceRule) -> SilenceRule) -> Unit,
    modifier: Modifier = Modifier,
) {
    Section(stringResource(R.string.notifications_silences), modifier, itemGap = ListItemDefaults.SegmentedGap) {
        SwitchRow(
            name = stringResource(R.string.notifications_silences_use),
            hint = stringResource(R.string.notifications_silences_hint),
            isOn = rule.isOn,
            onChange = { isOn -> onChange { it.copy(isOn = isOn) } },
            shapes = ListItemDefaults.segmentedShapes(index = 0, count = if (rule.isOn) ROWS else 1),
        )
        if (rule.isOn) {
            LeadRow(
                minutes = rule.leadMinutes,
                onChoose = { minutes -> onChange { it.copy(leadMinutes = minutes) } },
                shape = ListItemDefaults.segmentedShapes(index = 1, count = ROWS).shape,
            )
            SwitchRow(
                name = stringResource(R.string.notifications_silences_all),
                hint = stringResource(R.string.notifications_silences_all_hint),
                isOn = rule.isForAll,
                onChange = { isForAll -> onChange { it.copy(isForAll = isForAll) } },
                shapes = ListItemDefaults.segmentedShapes(index = ROWS - 1, count = ROWS),
            )
        }
    }
}

@Composable
private fun LeadRow(
    minutes: Int,
    onChoose: (Int) -> Unit,
    shape: Shape,
) {
    ButtonsRow(name = stringResource(R.string.notifications_lead), shape = shape) {
        ChipRow(Modifier.selectableGroup()) {
            LEADS.forEach { lead ->
                ToggleButton(
                    checked = lead == minutes,
                    onCheckedChange = { onChoose(lead) },
                    modifier = Modifier.semantics { role = Role.RadioButton },
                    colors = buttonColors(),
                ) { Text(leadText(lead)) }
            }
        }
    }
}

@Composable
@ReadOnlyComposable
private fun leadText(minutes: Int): String =
    if (minutes < HOUR) {
        stringResource(R.string.notifications_lead_minutes, minutes)
    } else {
        pluralStringResource(id = R.plurals.notifications_lead_hours, count = minutes / HOUR, minutes / HOUR)
    }
