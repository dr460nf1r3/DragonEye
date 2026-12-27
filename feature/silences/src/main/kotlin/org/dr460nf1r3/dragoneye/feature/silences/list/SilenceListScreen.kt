package org.dr460nf1r3.dragoneye.feature.silences.list

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.ui.layout.AddButton
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenTopBar
import org.dr460nf1r3.dragoneye.core.ui.silence.ManyAlertsDialog
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorState
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.time.deviceZone
import org.dr460nf1r3.dragoneye.feature.silences.R
import java.time.ZoneId
import java.time.ZoneOffset

@Composable
internal fun SilenceListRoute(
    onOpen: (SilenceId) -> Unit,
    onCreate: () -> Unit,
    onSignIn: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SilenceListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SilenceListScreen(
        state = state,
        zone = deviceZone(),
        actions =
            SilenceListActions(
                onBack = onBack,
                onSignIn = onSignIn,
                onCreate = onCreate,
                onOpen = { onOpen(it.id) },
                onRefresh = viewModel::refresh,
                onExtend = viewModel::extend,
                onExpire = viewModel::expire,
                onConfirm = viewModel::confirm,
                onCancel = viewModel::cancel,
                onUndo = viewModel::undo,
                onConsumeNotice = viewModel::consumeNotice,
            ),
        modifier = modifier,
    )
}

@Composable
internal fun SilenceListScreen(
    state: SilenceListState,
    zone: ZoneId,
    actions: SilenceListActions,
    modifier: Modifier = Modifier,
) {
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val snackbars = remember { SnackbarHostState() }
    val content = state as? SilenceListState.Content
    NoticeEffect(
        notice = content?.notice,
        zone = zone,
        host = snackbars,
        onUndo = actions.onUndo,
        onConsume = actions.onConsumeNotice,
    )
    val question = content?.question?.submission
    if (question != null) {
        ManyAlertsDialog(
            alerts = question.alerts,
            refusal = question.refusal,
            onConfirm = actions.onConfirm,
            onCancel = actions.onCancel,
        )
    }
    Scaffold(
        modifier = modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            ScreenTopBar(
                title = stringResource(R.string.silences_title),
                scrollBehavior = scroll,
                onBack = actions.onBack,
            )
        },
        snackbarHost = { SnackbarHost(snackbars) },
        floatingActionButton = {
            if (content != null) AddButton(stringResource(R.string.silences_new), actions.onCreate)
        },
    ) { insets ->
        val inside = Modifier.padding(insets)
        when (state) {
            SilenceListState.Loading -> {
                LoadingState(inside)
            }

            SilenceListState.NoProfile -> {
                NoProfile(inside)
            }

            is SilenceListState.Failed -> {
                ErrorState(
                    error = state.error,
                    onRetry = actions.onRefresh,
                    onSignIn = actions.onSignIn,
                    modifier = inside,
                )
            }

            is SilenceListState.Content -> {
                SilenceSections(state = state, zone = zone, actions = actions, insets = insets)
            }
        }
    }
}

@Composable
private fun NoProfile(modifier: Modifier = Modifier) {
    EmptyState(
        title = stringResource(R.string.silences_no_profile),
        explanation = stringResource(R.string.silences_no_profile_hint),
        modifier = modifier,
    )
}

@PreviewLightDark
@Composable
private fun SilenceListScreenPreview() {
    DragonEyeTheme(isMotionRemoved = false) {
        SilenceListScreen(SilenceListState.Content(emptyList()), ZoneOffset.UTC, SilenceListActions())
    }
}
