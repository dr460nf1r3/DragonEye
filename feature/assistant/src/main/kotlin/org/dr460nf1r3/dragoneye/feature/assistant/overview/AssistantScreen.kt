package org.dr460nf1r3.dragoneye.feature.assistant.overview

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.dr460nf1r3.dragoneye.core.assistant.connection.ConnectionId
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenColumn
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenTopBar
import org.dr460nf1r3.dragoneye.core.ui.layout.barScroll
import org.dr460nf1r3.dragoneye.core.ui.layout.rememberBarScroll
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeEffect
import org.dr460nf1r3.dragoneye.core.ui.state.message
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.assistant.ModelName
import org.dr460nf1r3.dragoneye.feature.assistant.R
import org.dr460nf1r3.dragoneye.core.ui.R as Common

@Composable
internal fun AssistantScreen(
    state: AssistantState,
    actions: AssistantActions,
    modifier: Modifier = Modifier,
) {
    val on = state as? AssistantState.On
    val scroll = rememberBarScroll()
    val snackbars = remember { SnackbarHostState() }
    NoticeEffect(
        notice = on?.notice,
        text = on?.notice?.text(),
        isFailure = on?.notice is AssistantNotice.Failed,
        host = snackbars,
        button = null,
        onButton = {},
        onConsume = actions.onForgetNotice,
    )
    Scaffold(
        topBar = {
            ScreenTopBar(
                title = stringResource(Common.string.ui_assistant),
                scroll = scroll,
                subtitle = on?.profile,
                onBack = actions.onBack,
            )
        },
        snackbarHost = { SnackbarHost(snackbars) },
        modifier = modifier.barScroll(scroll),
    ) { insets ->
        if (on == null) LoadingState(Modifier.padding(insets)) else Sections(on, actions, insets)
    }
}

@Composable
private fun Sections(
    state: AssistantState.On,
    actions: AssistantActions,
    insets: PaddingValues,
) {
    ScreenColumn(insets, gap = MaterialTheme.spacing.sectionGap) {
        ModelSection(state, actions)
        AccessSection(state.access, actions.onChooseAccess)
        InvestigationSection(state, actions.onInvestigate, actions.onOpenNotifications)
        PromptSection(state.isPromptEdited, actions.onEditInstructions)
        ChatSection(state.areChatsKept, actions.onKeepChats, actions.onDeleteChats)
    }
}

@Composable
@ReadOnlyComposable
private fun AssistantNotice.text(): String =
    when (this) {
        AssistantNotice.ChatsDeleted -> stringResource(R.string.assistant_chats_deleted)
        is AssistantNotice.Failed -> error.message().explanation
    }

@PreviewLightDark
@Composable
private fun AssistantScreenPreview() {
    DragonEyeTheme(isMotionRemoved = false) {
        AssistantScreen(
            state =
                AssistantState.On(
                    profile = "Home",
                    model =
                        ModelName(
                            id = ConnectionId("cloud"),
                            model = "claude-opus",
                            server = "models.example.org",
                            isAnthropic = true,
                        ),
                ),
            actions = AssistantActions(),
        )
    }
}
