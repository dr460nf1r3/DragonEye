package org.dr460nf1r3.dragoneye.feature.notifications.profile

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.dr460nf1r3.dragoneye.core.ui.choice.rowColors
import org.dr460nf1r3.dragoneye.core.ui.layout.Section
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorCard
import org.dr460nf1r3.dragoneye.feature.notifications.R
import org.dr460nf1r3.dragoneye.feature.notifications.overview.NotificationSettingsActions

/** The receivers of Alertmanager whose alerts the user wants on the phone. */
@Composable
internal fun ReceiversSection(
    settings: ProfileSettings,
    actions: NotificationSettingsActions,
    modifier: Modifier = Modifier,
) {
    Section(stringResource(R.string.notifications_receivers), modifier, itemGap = ListItemDefaults.SegmentedGap) {
        when (val receivers = settings.receivers) {
            Receivers.Loading -> {
                val description = stringResource(R.string.notifications_receivers_loading)
                LinearWavyProgressIndicator(Modifier.fillMaxWidth().semantics { contentDescription = description })
            }

            is Receivers.Failed -> {
                ErrorCard(
                    error = receivers.error,
                    onRetry = actions.onReloadReceivers,
                    onSignIn = actions.onEditProfile,
                )
            }

            is Receivers.Loaded -> {
                ReceiverRows(settings, receivers, actions)
            }
        }
    }
}

// A chosen receiver that Alertmanager lost stays in the list, because the user could not remove it otherwise.
@Composable
private fun ReceiverRows(
    settings: ProfileSettings,
    receivers: Receivers.Loaded,
    actions: NotificationSettingsActions,
) {
    val chosen = settings.chosenReceivers
    val names = (receivers.names + chosen).distinct()
    val count = names.size + 1
    ReceiverRow(
        name = stringResource(R.string.notifications_receivers_all),
        hint = stringResource(R.string.notifications_receivers_all_hint),
        isChosen = chosen.isEmpty(),
        onClick = actions.onChooseAllReceivers,
        index = 0,
        count = count,
    )
    names.forEachIndexed { index, name ->
        ReceiverRow(
            name = name,
            hint = stringResource(R.string.notifications_receiver_gone).takeIf { name !in receivers.names },
            isChosen = name in chosen,
            onClick = { actions.onToggleReceiver(name) },
            index = index + 1,
            count = count,
        )
    }
}

@Composable
private fun ReceiverRow(
    name: String,
    hint: String?,
    isChosen: Boolean,
    onClick: () -> Unit,
    index: Int,
    count: Int,
) {
    SegmentedListItem(
        checked = isChosen,
        onCheckedChange = { onClick() },
        shapes = ListItemDefaults.segmentedShapes(index, count),
        colors = rowColors(),
        leadingContent = { Checkbox(isChosen, onCheckedChange = null) },
        supportingContent = hint?.let { { Text(it) } },
    ) { Text(name) }
}
