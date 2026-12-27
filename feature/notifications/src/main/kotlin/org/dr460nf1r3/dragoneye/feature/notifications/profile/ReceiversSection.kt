package org.dr460nf1r3.dragoneye.feature.notifications.profile

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorAction
import org.dr460nf1r3.dragoneye.core.ui.state.message
import org.dr460nf1r3.dragoneye.core.ui.state.severity
import org.dr460nf1r3.dragoneye.feature.notifications.R
import org.dr460nf1r3.dragoneye.feature.notifications.component.BUTTON_HEIGHT
import org.dr460nf1r3.dragoneye.feature.notifications.component.Notice
import org.dr460nf1r3.dragoneye.feature.notifications.component.NoticeCard
import org.dr460nf1r3.dragoneye.feature.notifications.component.Section
import org.dr460nf1r3.dragoneye.feature.notifications.component.rowColors
import org.dr460nf1r3.dragoneye.feature.notifications.component.rowShapes
import org.dr460nf1r3.dragoneye.feature.notifications.overview.NotificationSettingsActions

/** The receivers of Alertmanager whose alerts the user wants on the phone. */
@Composable
internal fun ReceiversSection(
    settings: ProfileSettings,
    actions: NotificationSettingsActions,
    modifier: Modifier = Modifier,
) {
    Section(stringResource(R.string.notifications_receivers), modifier) {
        when (val receivers = settings.receivers) {
            Receivers.Loading -> {
                val description = stringResource(R.string.notifications_receivers_loading)
                LinearWavyProgressIndicator(Modifier.fillMaxWidth().semantics { contentDescription = description })
            }

            is Receivers.Failed -> {
                ReceiversError(receivers.error, actions)
            }

            is Receivers.Loaded -> {
                ReceiverRows(settings, receivers, actions)
            }
        }
    }
}

@Composable
private fun ReceiversError(
    error: StackError,
    actions: NotificationSettingsActions,
) {
    val message = error.message()
    NoticeCard(Notice(severity = error.severity, title = message.title, text = message.explanation)) {
        ErrorAction(
            error = error,
            onRetry = actions.onReloadReceivers,
            onSignIn = actions.onEditProfile,
            modifier = Modifier.heightIn(min = BUTTON_HEIGHT),
        )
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
        shapes = rowShapes(index, count),
        colors = rowColors(),
        leadingContent = { Checkbox(isChosen, onCheckedChange = null) },
        supportingContent = hint?.let { { Text(it) } },
    ) { Text(name) }
}
