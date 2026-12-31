package org.dr460nf1r3.dragoneye.feature.alerts.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertGroup
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.ui.choice.SelectionMark
import org.dr460nf1r3.dragoneye.core.ui.layout.SectionHeading
import org.dr460nf1r3.dragoneye.core.ui.layout.VisibleSizes
import org.dr460nf1r3.dragoneye.core.ui.layout.headingItem
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.alerts.R
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

/**
 * The shared labels of a group, with the actions for all alerts below it that are not silenced yet. The first group
 * below the name of its profile has no space above it. With a [selection] the heading selects the whole group.
 */
@Composable
internal fun GroupHeading(
    group: AlertGroup,
    choice: ListChoice,
    isFirst: Boolean,
    selection: ToggleableState?,
    onSelect: () -> Unit,
    onAcknowledge: (List<Alert>) -> Unit,
    onSilence: (List<Alert>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = group.title(choice)
    val open = group.alerts.filter { it.state != AlertState.SILENCED }
    VisibleSizes {
        Row(
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.chipGap),
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                modifier
                    .fillMaxWidth()
                    .headingItem(isFirst)
                    .selectsGroup(selection, onSelect)
                    .heightIn(min = IconButtonDefaults.smallContainerSize().height),
        ) {
            SectionHeading(title, Modifier.weight(1f))
            if (selection != null) {
                SelectionMark(selection)
            } else if (open.isNotEmpty()) {
                IconButton(onClick = { onSilence(open) }) {
                    Icon(
                        painter = painterResource(R.drawable.alerts_silence),
                        contentDescription =
                            pluralStringResource(
                                id = R.plurals.alerts_silence_group,
                                count = open.size,
                                open.size,
                                title,
                            ),
                    )
                }
                FilledTonalIconButton(onClick = { onAcknowledge(open) }) {
                    Icon(
                        painter = painterResource(Icons.drawable.ui_done),
                        contentDescription =
                            pluralStringResource(
                                id = R.plurals.alerts_acknowledge_group,
                                count = open.size,
                                open.size,
                                title,
                            ),
                    )
                }
            }
        }
    }
}

private fun Modifier.selectsGroup(
    selection: ToggleableState?,
    onSelect: () -> Unit,
): Modifier =
    if (selection == null) this else triStateToggleable(state = selection, role = Role.Checkbox, onClick = onSelect)

// The values of the labels. The name of a label is only necessary if the group does not have it.
@Composable
@ReadOnlyComposable
private fun AlertGroup.title(choice: ListChoice): String {
    val parts = mutableListOf<String>()
    choice.groupBy.forEach { name -> parts += labels[name] ?: stringResource(R.string.alerts_without, name) }
    return parts.joinToString(separator = " · ").ifEmpty { stringResource(R.string.alerts_all) }
}
