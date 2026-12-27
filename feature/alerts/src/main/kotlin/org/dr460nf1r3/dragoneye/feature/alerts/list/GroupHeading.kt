package org.dr460nf1r3.dragoneye.feature.alerts.list

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertGroup
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.feature.alerts.R

/** The shared labels of a group, with the actions for all alerts below it that are not silenced yet. */
@Composable
internal fun GroupHeading(
    group: AlertGroup,
    choice: ListChoice,
    onAcknowledge: (List<Alert>) -> Unit,
    onSilence: (List<Alert>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = group.title(choice)
    val open = group.alerts.filter { it.state != AlertState.SILENCED }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().padding(start = 4.dp, top = 12.dp, bottom = 4.dp).heightIn(min = 48.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMediumEmphasized,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        if (open.isNotEmpty()) {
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
                    painter = painterResource(R.drawable.alerts_check),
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

// The values of the labels. The name of a label is only necessary if the group does not have it.
@Composable
@ReadOnlyComposable
private fun AlertGroup.title(choice: ListChoice): String {
    val parts = mutableListOf<String>()
    choice.groupBy.forEach { name -> parts += labels[name] ?: stringResource(R.string.alerts_without, name) }
    return parts.joinToString(separator = " · ").ifEmpty { stringResource(R.string.alerts_all) }
}
