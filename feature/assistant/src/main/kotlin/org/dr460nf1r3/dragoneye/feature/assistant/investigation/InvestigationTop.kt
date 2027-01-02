package org.dr460nf1r3.dragoneye.feature.assistant.investigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.notify.InvestigationState
import org.dr460nf1r3.dragoneye.core.ui.button.FirstButton
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import org.dr460nf1r3.dragoneye.core.ui.time.currentMinute
import org.dr460nf1r3.dragoneye.core.ui.time.deviceZone
import org.dr460nf1r3.dragoneye.feature.assistant.R
import org.dr460nf1r3.dragoneye.feature.assistant.chat.ChatActions
import org.dr460nf1r3.dragoneye.feature.assistant.chat.ChatScreenState
import org.dr460nf1r3.dragoneye.feature.assistant.chat.ConversationTop
import org.dr460nf1r3.dragoneye.feature.assistant.chat.News
import org.dr460nf1r3.dragoneye.feature.assistant.chat.firstQuestions
import org.dr460nf1r3.dragoneye.core.ui.R as Common

/** The card and the alerts above the answers, while the card [isOpen]. */
internal fun investigationTop(
    page: InvestigationPage.Shown,
    isOpen: Boolean,
    actions: ChatActions,
    alerts: InvestigatedAlerts,
): ConversationTop =
    ConversationTop(unasked = page.unasked, isOpen = isOpen) {
        if (isOpen) {
            item("verdict") { Verdict(page, actions, alerts) }
        }
        if (page.investigation.state is InvestigationState.Judged && page.chat.chat == null) {
            item("not kept") {
                Text(
                    text = stringResource(R.string.assistant_investigation_not_kept),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            firstQuestions(page.chat, actions.onAsk)
        }
    }

@Composable
private fun Verdict(
    page: InvestigationPage.Shown,
    actions: ChatActions,
    alerts: InvestigatedAlerts,
    modifier: Modifier = Modifier,
) {
    val state = page.investigation.state
    val button: @Composable () -> Unit = { AskButton(page.chat, actions) }
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.cardGap), modifier = modifier) {
        VerdictCard(
            state = state,
            time = ShownTime(now = currentMinute(), zone = deviceZone()),
            content = button.takeIf { state is InvestigationState.Failed && !page.hasFollowUp },
        )
        alerts.rows(page.profile.id, page.investigation.alerts)
    }
}

@Composable
private fun AskButton(
    chat: ChatScreenState,
    actions: ChatActions,
) {
    val question = stringArrayResource(R.array.assistant_chat_start_alert).first()
    if (chat.model == null) {
        FirstButton(stringResource(Common.string.ui_open_settings), actions.onSettings)
    } else {
        FirstButton(
            text = stringResource(R.string.assistant_investigation_ask),
            onClick = { actions.onAsk(question) },
            isEnabled = !chat.isOffline && !chat.isRunning,
        )
    }
}

/** Tells a screen reader the verdict when it arrives while the user waits on the screen. */
@Composable
internal fun InvestigationNews(state: InvestigationState) {
    val title = stringResource(state.title)
    val isRunning = state is InvestigationState.Running
    val text = if (isRunning) title else stringResource(R.string.assistant_two_parts, title, state.explanation())
    News(isRunning = isRunning, text = text)
}
