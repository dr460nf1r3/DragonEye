package org.dr460nf1r3.dragoneye.feature.logs.screen

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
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
import org.dr460nf1r3.dragoneye.core.queryview.NoLogSource
import org.dr460nf1r3.dragoneye.core.queryview.QueryScaffold
import org.dr460nf1r3.dragoneye.core.queryview.SaveQuestion
import org.dr460nf1r3.dragoneye.core.queryview.keptActions
import org.dr460nf1r3.dragoneye.core.ui.button.FirstButton
import org.dr460nf1r3.dragoneye.core.ui.layout.BarActions
import org.dr460nf1r3.dragoneye.core.ui.layout.Menu
import org.dr460nf1r3.dragoneye.core.ui.navigation.menuEntries
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorState
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.state.MissingSetup
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.logs.R
import org.dr460nf1r3.dragoneye.feature.logs.editor.LogDraft
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogsLinks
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
    var isNaming by rememberSaveable { mutableStateOf(false) }
    var isDisplayOpen by rememberSaveable { mutableStateOf(false) }
    QueryScaffold(
        title = stringResource(R.string.logs_title),
        onBack = actions.onBack,
        actions =
            barActions(
                state = state,
                links = actions.links,
                onSave = { isNaming = true },
                onDisplay = { isDisplayOpen = true },
            ),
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
                NoLogSource(actions.links.onOpenProfile, Modifier.padding(insets))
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
    if (state is LogsState.Open) {
        if (isNaming) SaveQuestion(state.kept, actions.onSave, onClose = { isNaming = false })
        if (isDisplayOpen) {
            SettingsSheet(state.settings, actions.onChangeSettings, onDismiss = { isDisplayOpen = false })
        }
    }
}

@Composable
@ReadOnlyComposable
private fun barActions(
    state: LogsState,
    links: LogsLinks,
    onSave: () -> Unit,
    onDisplay: () -> Unit,
): BarActions {
    val common = links.common.menuEntries()
    if (state !is LogsState.Open) return BarActions(common = common)
    val display = Menu.Entry(stringResource(R.string.logs_display), onDisplay, icon = R.drawable.logs_display)
    return BarActions(
        icons = keptActions(state.draft.expression.isNotBlank(), onSave = onSave, onOpenLog = links.onOpenLog),
        entries = listOf(display),
        common = common,
    )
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
        FirstButton(stringResource(R.string.logs_build), onBuild)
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
