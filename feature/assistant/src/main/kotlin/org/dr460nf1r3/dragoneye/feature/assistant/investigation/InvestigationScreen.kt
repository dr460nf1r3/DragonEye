package org.dr460nf1r3.dragoneye.feature.assistant.investigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.dr460nf1r3.dragoneye.core.ui.layout.BarActions
import org.dr460nf1r3.dragoneye.core.ui.layout.LocalAssistant
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenTopBar
import org.dr460nf1r3.dragoneye.core.ui.layout.barScroll
import org.dr460nf1r3.dragoneye.core.ui.layout.readableWidth
import org.dr460nf1r3.dragoneye.core.ui.layout.rememberBarScroll
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.assistant.R
import org.dr460nf1r3.dragoneye.feature.assistant.chat.ChatActions
import org.dr460nf1r3.dragoneye.feature.assistant.chat.Conversation
import org.dr460nf1r3.dragoneye.feature.assistant.chat.ManyAlertsQuestion
import org.dr460nf1r3.dragoneye.feature.assistant.chat.QuestionArea
import org.dr460nf1r3.dragoneye.feature.assistant.chat.commonName
import org.dr460nf1r3.dragoneye.feature.assistant.chat.nameOfAlerts
import org.dr460nf1r3.dragoneye.feature.assistant.chat.settingsEntry
import org.dr460nf1r3.dragoneye.feature.assistant.chat.tokensEntry

/** The verdict about new alerts with the alerts, the answer behind it, and a field for more questions. */
@Composable
internal fun InvestigationScreen(
    page: InvestigationPage,
    draft: TextFieldState,
    actions: ChatActions,
    alerts: InvestigatedAlerts,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shown = page as? InvestigationPage.Shown
    val scroll = rememberBarScroll()
    val snackbars = remember { SnackbarHostState() }
    CompositionLocalProvider(LocalAssistant provides null) {
        Scaffold(
            topBar = {
                ScreenTopBar(
                    title = shown?.run { nameOfAlerts(investigation.alerts.commonName, investigation.alerts.size) },
                    scroll = scroll,
                    subtitle = shown?.run { profile.name },
                    onBack = onBack,
                    actions = shown?.let { barActions(it, actions) } ?: BarActions(),
                )
            },
            bottomBar = { shown?.let { Questions(it, draft, actions) } },
            snackbarHost = { SnackbarHost(snackbars) },
            modifier = modifier.barScroll(scroll).imePadding(),
        ) { insets ->
            when (page) {
                InvestigationPage.Loading -> LoadingState(Modifier.padding(insets))
                InvestigationPage.Over -> Over(Modifier.padding(insets))
                is InvestigationPage.Shown -> Answers(page = page, actions = actions, alerts = alerts, insets = insets)
            }
        }
        if (shown != null) {
            ManyAlertsQuestion(shown.chat, actions.suggestions)
            alerts.feedback(snackbars)
        }
    }
}

@Composable
@ReadOnlyComposable
private fun barActions(
    page: InvestigationPage.Shown,
    actions: ChatActions,
) = BarActions(entries = listOf(settingsEntry(actions)), common = listOfNotNull(tokensEntry(page.chat)))

@Composable
private fun Over(modifier: Modifier = Modifier) {
    EmptyState(
        title = stringResource(R.string.assistant_investigation_over),
        explanation = stringResource(R.string.assistant_investigation_over_hint),
        modifier = modifier,
    )
}

// A question closes the card, because its answer needs the space.
@Composable
private fun Answers(
    page: InvestigationPage.Shown,
    actions: ChatActions,
    alerts: InvestigatedAlerts,
    insets: PaddingValues,
) {
    val spacing = MaterialTheme.spacing
    var isOpen by rememberSaveable(page.chat.turns.size, page.hasFollowUp) { mutableStateOf(!page.hasFollowUp) }
    BelowTitle(Modifier.padding(insets)) {
        InvestigationNews(page.investigation.state)
        Column(
            verticalArrangement = Arrangement.spacedBy(spacing.partGap),
            modifier = Modifier.padding(top = spacing.contentTop),
        ) {
            if (!isOpen) {
                VerdictLine(
                    state = page.investigation.state,
                    alerts = nameOfAlerts(page.investigation.alerts.commonName, page.investigation.alerts.size),
                    onOpen = { isOpen = true },
                )
            }
            Conversation(
                state = page.chat,
                actions = actions,
                modifier = Modifier.weight(1f),
                top = investigationTop(page = page, isOpen = isOpen, actions = actions, alerts = alerts),
            )
        }
    }
}

@Composable
private fun Questions(
    page: InvestigationPage.Shown,
    draft: TextFieldState,
    actions: ChatActions,
) {
    val sides = WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
    BelowTitle(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(sides))) {
        QuestionArea(
            state = page.chat,
            draft = draft,
            actions = actions,
            modifier = Modifier.padding(vertical = MaterialTheme.spacing.itemGap),
            label = stringResource(R.string.assistant_investigation_question),
        )
    }
}

@Composable
private fun BelowTitle(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(modifier.padding(horizontal = MaterialTheme.spacing.screenMargin).readableWidth()) { content() }
}

@PreviewLightDark
@Composable
private fun InvestigationScreenPreview() {
    DragonEyeTheme(isMotionRemoved = false) {
        InvestigationScreen(
            page = InvestigationPage.Over,
            draft = TextFieldState(),
            actions = ChatActions(),
            alerts = InvestigatedAlerts(),
            onBack = {},
        )
    }
}
