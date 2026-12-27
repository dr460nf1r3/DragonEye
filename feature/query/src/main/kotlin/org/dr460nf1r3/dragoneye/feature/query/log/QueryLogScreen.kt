package org.dr460nf1r3.dragoneye.feature.query.log

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog
import org.dr460nf1r3.dragoneye.core.ui.navigation.BackButton
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.query.R
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

private val TWO_LISTS = 840.dp

/** A wide window has space for both lists, so it does not need [shown]. */
@Composable
internal fun QueryLogScreen(
    state: QueryLogState,
    shown: ShownList,
    zone: ZoneId,
    actions: QueryLogActions,
    modifier: Modifier = Modifier,
) {
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val snackbars = remember { SnackbarHostState() }
    val content = state as? QueryLogState.Content
    DeletionNotice(deletion = content?.deletion, snackbars = snackbars, actions = actions)
    BoxWithConstraints(modifier) {
        val isWide = maxWidth >= TWO_LISTS
        val isHistoryVisible = isWide || shown == ShownList.PAST
        val hasHistory = content != null && content.past.isNotEmpty()
        Scaffold(
            topBar = {
                MediumFlexibleTopAppBar(
                    title = { Text(stringResource(R.string.query_log_title)) },
                    navigationIcon = { BackButton(actions.onBack) },
                    actions = {
                        if (isHistoryVisible && hasHistory) {
                            DeleteHistoryButton(actions.onDeleteHistory)
                        }
                    },
                    scrollBehavior = scroll,
                )
            },
            snackbarHost = { SnackbarHost(snackbars) },
            modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        ) { insets ->
            when (state) {
                QueryLogState.Loading -> {
                    LoadingState(Modifier.padding(insets))
                }

                QueryLogState.NoProfile -> {
                    EmptyState(
                        title = stringResource(R.string.query_log_no_profile),
                        explanation = stringResource(R.string.query_log_no_profile_hint),
                        modifier = Modifier.padding(insets),
                    )
                }

                is QueryLogState.Content -> {
                    QueryLists(
                        state = state,
                        zone = zone,
                        shown = shown,
                        isWide = isWide,
                        bottom = insets.calculateBottomPadding(),
                        actions = actions,
                        modifier = Modifier.padding(insets.withoutBottom()),
                    )
                }
            }
        }
    }
}

// The rows scroll behind the navigation bar.
@Composable
@ReadOnlyComposable
private fun PaddingValues.withoutBottom(): PaddingValues {
    val direction = LocalLayoutDirection.current
    return PaddingValues(
        start = calculateStartPadding(direction),
        top = calculateTopPadding(),
        end = calculateEndPadding(direction),
    )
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
