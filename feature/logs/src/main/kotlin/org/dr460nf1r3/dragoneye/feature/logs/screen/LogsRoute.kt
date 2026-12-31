package org.dr460nf1r3.dragoneye.feature.logs.screen

import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dr460nf1r3.dragoneye.core.ui.navigation.ReportContent
import org.dr460nf1r3.dragoneye.core.ui.time.deviceZone
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogsKey
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogsLinks

/** The view model has the text. The state of the field follows it when something else than the field changes it. */
@Composable
internal fun LogsRoute(
    key: LogsKey,
    onBack: () -> Unit,
    links: LogsLinks,
    isSignedOut: Boolean,
    modifier: Modifier = Modifier,
    viewModel: LogsViewModel = hiltViewModel<LogsViewModel, LogsViewModel.Factory> { it.create(key) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReportContent(remember(state) { state.shown() })
    val drafts = viewModel.drafts
    val text = rememberTextFieldState(drafts.expression)
    val revision = (state as? LogsState.Open)?.run { draft.revision }
    LaunchedEffect(drafts, text, revision) {
        if (text.text.toString() != drafts.expression) text.setTextAndPlaceCursorAtEnd(drafts.expression)
        snapshotFlow { text.text.toString() }.collect(drafts::type)
    }
    val live = viewModel.live
    LifecycleStartEffect(live) {
        live.show(isVisible = true)
        onStopOrDispose { live.show(isVisible = false) }
    }
    LogsScreen(
        state = if (isSignedOut) state.signedOut() else state,
        text = text,
        zone = deviceZone(),
        actions =
            LogsActions(
                onBack = onBack.takeIf { key.link != null },
                links = links,
                onRetryLink = viewModel::solveLink,
                onSkipLink = viewModel.linked::skip,
                onSwitch = drafts::switchTo,
                onBuild = drafts::build,
                onAskLabels = viewModel::askLabels,
                onShowWindow = viewModel::show,
                onRun = { viewModel.run() },
                onStop = viewModel::stop,
                onLive = live::start,
                onRetryLive = live::retry,
                onFollow = live::follow,
                onRefresh = viewModel::refresh,
                onOpenNumbers = { links.onOpenNumbers(viewModel.search) },
                onLoadOlder = viewModel::loadOlder,
                onFilter = viewModel::filter,
                onChangeSettings = viewModel::change,
                onSave = viewModel::save,
                onForgetNotice = viewModel::forgetNotice,
            ),
        modifier = modifier,
    )
}
