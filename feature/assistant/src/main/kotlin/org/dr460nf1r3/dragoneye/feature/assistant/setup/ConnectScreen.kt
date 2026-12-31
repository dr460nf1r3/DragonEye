package org.dr460nf1r3.dragoneye.feature.assistant.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenColumn
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenTopBar
import org.dr460nf1r3.dragoneye.core.ui.layout.barScroll
import org.dr460nf1r3.dragoneye.core.ui.layout.rememberBarScroll
import org.dr460nf1r3.dragoneye.core.ui.permission.LocalNetworkDialog
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.assistant.R

@Composable
internal fun ConnectScreen(
    state: ConnectState,
    key: TextFieldState,
    actions: ConnectActions,
    modifier: Modifier = Modifier,
) {
    val editing = state as? ConnectState.Editing
    val scroll = rememberBarScroll()
    Scaffold(
        topBar = {
            ScreenTopBar(
                title =
                    stringResource(
                        if (editing?.isNew == false) R.string.assistant_edit else R.string.assistant_connect,
                    ),
                scroll = scroll,
                subtitle = editing?.takeIf { it.isNew }?.let { stringResource(R.string.assistant_for, it.profile) },
                onBack = actions.onBack,
            )
        },
        modifier = modifier.barScroll(scroll).imePadding(),
    ) { insets ->
        if (editing == null) {
            LoadingState(Modifier.padding(insets))
        } else {
            Form(state = editing, key = key, actions = actions, insets = insets)
            Question(state = editing, actions = actions)
        }
    }
}

@Composable
private fun Form(
    state: ConnectState.Editing,
    key: TextFieldState,
    actions: ConnectActions,
    insets: PaddingValues,
) {
    val spacing = MaterialTheme.spacing
    ScreenColumn(insets, gap = spacing.sectionGap) {
        if (state.isNew) {
            Text(
                text = stringResource(R.string.assistant_connect_hint),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        if (state.offered.isNotEmpty()) OfferedConnections(StableList(state.offered), actions.onOffer)
        FormatChoice(state, actions.onChange)
        Column(verticalArrangement = Arrangement.spacedBy(spacing.partGap)) {
            AddressField(state, actions.onChange)
            KeyField(state, key)
            ModelField(state, actions)
        }
        MoreFields(state, actions.onChange)
        CheckArea(state, actions)
    }
}

@Composable
private fun Question(
    state: ConnectState.Editing,
    actions: ConnectActions,
) {
    when (val step = state.step) {
        is ConnectStep.AskLocalNetwork -> {
            LocalNetworkDialog(host = step.host, onAnswer = actions.onContinue)
        }

        is ConnectStep.Warning -> {
            DataDialog(
                server = step.server,
                isNew = state.isNew,
                onConfirm = actions.onConfirm,
                onDismiss = actions.onDismiss,
            )
        }

        ConnectStep.Checking, null -> {}
    }
    state.models?.let { models ->
        ModelSheet(
            list = models.list,
            chosen = state.form.model,
            onChoose = { name -> actions.onChange(state.form.copy(model = name)) },
            onDismiss = actions.onDismiss,
        )
    }
}

@PreviewLightDark
@Composable
private fun ConnectScreenPreview() {
    DragonEyeTheme(isMotionRemoved = false) {
        ConnectScreen(
            state = ConnectState.Editing(profile = "Home"),
            key = TextFieldState(),
            actions = ConnectActions(),
        )
    }
}
