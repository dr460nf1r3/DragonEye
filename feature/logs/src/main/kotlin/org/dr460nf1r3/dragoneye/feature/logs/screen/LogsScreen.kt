package org.dr460nf1r3.dragoneye.feature.logs.screen

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.dr460nf1r3.dragoneye.core.logs.logql.BuilderQuery
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.model.visibleName
import org.dr460nf1r3.dragoneye.core.queryview.KeptButtons
import org.dr460nf1r3.dragoneye.core.queryview.QueryScaffold
import org.dr460nf1r3.dragoneye.core.ui.layout.Menu
import org.dr460nf1r3.dragoneye.core.ui.layout.OverflowMenu
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorState
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.state.MissingSetup
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.logs.R
import org.dr460nf1r3.dragoneye.feature.logs.editor.LogDraft
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import org.dr460nf1r3.dragoneye.core.ui.R as Common

@Composable
internal fun LogsScreen(
    state: LogsState,
    text: TextFieldState,
    zone: ZoneId,
    actions: LogsActions,
    modifier: Modifier = Modifier,
) {
    QueryScaffold(
        title = stringResource(R.string.logs_title),
        onBack = actions.onBack,
        actions = { BarActions(state, actions) },
        notice = (state as? LogsState.Open)?.run { kept.notice },
        onForgetNotice = actions.onForgetNotice,
        modifier = modifier,
    ) { insets ->
        when (state) {
            LogsState.Loading -> {
                LoadingState(Modifier.padding(insets))
            }

            LogsState.NoProfile -> {
                MissingSetup(
                    title = Common.string.ui_no_profile,
                    explanation = R.string.logs_no_profile_hint,
                    onOpenSettings = actions.links.common.onOpenSettings,
                    modifier = Modifier.padding(insets),
                )
            }

            LogsState.NoSource -> {
                NoSource(actions.links.onOpenProfile, Modifier.padding(insets))
            }

            is LogsState.Failed -> {
                ErrorState(
                    error = state.error,
                    onRetry = actions.onRetryLink,
                    onSignIn = actions.links.common.onSignIn,
                    modifier = Modifier.padding(insets),
                )
            }

            is LogsState.NoLabels -> {
                NoLabels(state = state, onBuild = actions.onSkipLink, modifier = Modifier.padding(insets))
            }

            is LogsState.Open -> {
                LogPanes(state = state, text = text, zone = zone, actions = actions, insets = insets)
            }
        }
    }
}

@Composable
private fun RowScope.BarActions(
    state: LogsState,
    actions: LogsActions,
) {
    val links = actions.links
    var isDisplayOpen by rememberSaveable { mutableStateOf(false) }
    val display = Menu.Entry(stringResource(R.string.logs_display), onClick = { isDisplayOpen = true })
    if (state is LogsState.Open) {
        KeptButtons(
            kept = state.kept,
            canSave = state.draft.expression.isNotBlank(),
            onSave = actions.onSave,
            onOpenLog = links.onOpenLog,
        )
        if (isDisplayOpen) {
            SettingsSheet(state.settings, actions.onChangeSettings, onDismiss = { isDisplayOpen = false })
        }
    }
    OverflowMenu(
        Menu(
            listOfNotNull(
                display.takeIf { state is LogsState.Open },
                Menu.Entry(stringResource(R.string.logs_stack_health), links.common.onOpenStackHealth),
                Menu.Entry(stringResource(R.string.logs_settings), links.common.onOpenSettings),
            ),
        ),
    )
}

@Composable
private fun NoSource(
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    EmptyState(
        title = stringResource(R.string.logs_no_source),
        explanation = stringResource(R.string.logs_no_source_hint),
        modifier = modifier,
    ) {
        Button(onOpenProfile) { Text(stringResource(R.string.logs_open_profile)) }
    }
}

@Composable
private fun NoLabels(
    state: LogsState.NoLabels,
    onBuild: () -> Unit,
    modifier: Modifier = Modifier,
) {
    EmptyState(
        title = stringResource(R.string.logs_no_labels),
        explanation =
            if (state.names.isEmpty()) {
                stringResource(R.string.logs_no_labels_none)
            } else {
                stringResource(R.string.logs_no_labels_hint, visibleName(state.names.joinToString()))
            },
        modifier = modifier,
    ) {
        Button(onBuild) { Text(stringResource(R.string.logs_build)) }
    }
}

@PreviewLightDark
@Composable
private fun LogsScreenPreview() {
    val period = TimeRange(start = Instant.EPOCH, end = Instant.EPOCH.plusSeconds(3600))
    DragonEyeTheme(isMotionRemoved = false) {
        LogsScreen(
            state = LogsState.Open(draft = LogDraft(), builder = BuilderQuery(), period = period, ranAt = period.end),
            text = rememberTextFieldState(),
            zone = ZoneOffset.UTC,
            actions = LogsActions(),
        )
    }
}
