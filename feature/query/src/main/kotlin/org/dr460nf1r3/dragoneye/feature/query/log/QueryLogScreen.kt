package org.dr460nf1r3.dragoneye.feature.query.log

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog
import org.dr460nf1r3.dragoneye.core.ui.layout.BarActions
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenTopBar
import org.dr460nf1r3.dragoneye.core.ui.layout.barScroll
import org.dr460nf1r3.dragoneye.core.ui.layout.rememberBarScroll
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorState
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.theme.WindowWidth
import org.dr460nf1r3.dragoneye.feature.query.R
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

/** A wide window has space for both lists, so it does not need [shown]. */
@Composable
internal fun QueryLogScreen(
    state: QueryLogState,
    shown: ShownList,
    zone: ZoneId,
    actions: QueryLogActions,
    modifier: Modifier = Modifier,
) {
    val scroll = rememberBarScroll()
    val snackbars = remember { SnackbarHostState() }
    val content = state as? QueryLogState.Content
    DeletionNotice(
        deletion = content?.deletion,
        refusal = content?.refusal,
        snackbars = snackbars,
        actions = actions,
    )
    var isAsking by rememberSaveable { mutableStateOf(false) }
    val delete = deleteHistoryAction(onAsk = { isAsking = true })
    if (isAsking) {
        DeleteHistoryDialog(
            onConfirm = {
                isAsking = false
                actions.onDeleteHistory()
            },
            onCancel = { isAsking = false },
        )
    }
    BoxWithConstraints(modifier) {
        val isWide = maxWidth >= WindowWidth.Expanded
        val isHistoryVisible = isWide || shown == ShownList.PAST
        val hasHistory = content != null && content.past.isNotEmpty()
        Scaffold(
            topBar = {
                ScreenTopBar(
                    title = stringResource(R.string.query_log_title),
                    scroll = scroll,
                    onBack = actions.onBack,
                    actions = BarActions(listOf(delete.takeIf { isHistoryVisible && hasHistory })),
                )
            },
            snackbarHost = { SnackbarHost(snackbars) },
            modifier = Modifier.barScroll(scroll),
        ) { insets ->
            QueryLogBody(state, actions.onSignIn, Modifier.padding(insets)) { content ->
                QueryLists(
                    state = content,
                    zone = zone,
                    shown = shown,
                    isWide = isWide,
                    insets = insets,
                    actions = actions,
                )
            }
        }
    }
}

// The lists get no modifier, because they scroll under the bars.
@Composable
private fun QueryLogBody(
    state: QueryLogState,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
    lists: @Composable (QueryLogState.Content) -> Unit,
) {
    when (state) {
        QueryLogState.Loading -> {
            LoadingState(modifier)
        }

        QueryLogState.NoProfile -> {
            EmptyState(
                title = stringResource(R.string.query_no_profile),
                explanation = stringResource(R.string.query_log_no_profile_hint),
                modifier = modifier,
            )
        }

        QueryLogState.SignedOut -> {
            ErrorState(error = StackError.SignedOut, onRetry = {}, onSignIn = onSignIn, modifier = modifier)
        }

        is QueryLogState.Content -> {
            lists(state)
        }
    }
}

@PreviewLightDark
@Composable
private fun QueryLogScreenPreview() {
    val entry = QueryLog.Past(expression = "up", mode = ConsoleQuery.Mode.TABLE, ranAt = Instant.EPOCH)
    DragonEyeTheme(isMotionRemoved = false) {
        QueryLogScreen(
            state =
                QueryLogState.Content(
                    profile = ProfileId("home"),
                    past = listOf(LoggedQuery.Past(entry)),
                    saved = emptyList(),
                ),
            shown = ShownList.PAST,
            zone = ZoneOffset.UTC,
            actions = QueryLogActions(),
        )
    }
}
