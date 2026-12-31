package org.dr460nf1r3.dragoneye.feature.logs.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.logql.LineFilterRequest
import org.dr460nf1r3.dragoneye.core.logs.run.LogResult
import org.dr460nf1r3.dragoneye.core.logs.surrounding.LinePlace
import org.dr460nf1r3.dragoneye.core.logview.LogLineDetail
import org.dr460nf1r3.dragoneye.core.logview.LogLineSheet
import org.dr460nf1r3.dragoneye.core.logview.rememberOpenLine
import org.dr460nf1r3.dragoneye.core.ui.layout.ListWithDetail
import org.dr460nf1r3.dragoneye.core.ui.layout.closeOnBack
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import org.dr460nf1r3.dragoneye.core.ui.theme.WindowWidth
import org.dr460nf1r3.dragoneye.feature.logs.R
import org.dr460nf1r3.dragoneye.feature.logs.editor.LogEditor
import org.dr460nf1r3.dragoneye.feature.logs.list.FollowNewest
import org.dr460nf1r3.dragoneye.feature.logs.list.LogList
import org.dr460nf1r3.dragoneye.feature.logs.list.WaitingLines
import java.time.ZoneId

/** An expanded window shows the chosen line next to the list. A smaller one shows it in a sheet. */
@Composable
internal fun LogPanes(
    state: LogsState.Open,
    text: TextFieldState,
    zone: ZoneId,
    actions: LogsActions,
    insets: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val answer = state.result.answer
    val open = rememberOpenLine(remember(answer?.lines) { answer?.run { StableList(lines) } })
    val line = open.line
    val showSurrounding = answer?.surroundingLink(actions)
    val list = rememberLazyListState()
    StartAtTop(list, run = answer?.number)
    val scope = rememberCoroutineScope()
    val live = state.live
    if (live.isOn) FollowNewest(state = state, list = list, isLineOpen = line != null, onFollow = actions.onFollow)
    BoxWithConstraints(if (live.isOn) modifier.keepScreenOn() else modifier) {
        val isWide = maxWidth >= WindowWidth.Expanded
        val closing by closeOnBack(isOpen = isWide && line != null, onClose = open::close)
        val pane: @Composable () -> Unit = {
            LinePane(
                line = line,
                zone = zone,
                onShowSurrounding = showSurrounding,
                onFilter = actions.onFilter,
                modifier = Modifier.graphicsLayer { alpha = 1f - closing },
            )
        }
        ListWithDetail(
            insets = insets,
            detail = pane.takeIf { isWide && !state.isForNumbers && !answer?.lines.isNullOrEmpty() },
        ) { listInsets ->
            Box {
                LogList(
                    state = state,
                    zone = zone,
                    chosen = open.key.takeIf { isWide },
                    list = list,
                    onChoose = open::show,
                    actions = actions,
                    insets = listInsets,
                ) { LogEditor(state = state, text = text, zone = zone, actions = actions) }
                WaitingLines(
                    count = live.waiting,
                    onShow = {
                        open.close()
                        scope.launch { list.scrollToItem(0) }
                    },
                    modifier =
                        Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = listInsets.calculateBottomPadding()),
                )
            }
        }
        if (!isWide && line != null) {
            LogLineSheet(
                line = line,
                zone = zone,
                onDismiss = open::close,
                onShowSurrounding = showSurrounding,
                onFilter = actions.onFilter,
            )
        }
    }
}

@Composable
private fun LinePane(
    line: LogLine?,
    zone: ZoneId,
    onShowSurrounding: ((LogLine) -> Unit)?,
    onFilter: (LineFilterRequest) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier) {
        if (line == null) {
            EmptyState(
                title = stringResource(R.string.logs_choose),
                explanation = stringResource(R.string.logs_choose_hint),
            )
        } else {
            LogLineDetail(
                line = line,
                zone = zone,
                onClose = null,
                onShowSurrounding = onShowSurrounding,
                onFilter = onFilter,
            )
        }
    }
}

// A new run has other lines. The number is saved, so a rotation keeps the place in the list.
@Composable
private fun StartAtTop(
    list: LazyListState,
    run: Int?,
) {
    var shown by rememberSaveable { mutableIntStateOf(run ?: 0) }
    LaunchedEffect(run) {
        if (run != null && run != shown) {
            shown = run
            list.scrollToItem(0)
        }
    }
}

private fun LogResult.Answer.surroundingLink(actions: LogsActions): (LogLine) -> Unit =
    { line -> actions.links.onShowSurrounding(LinePlace(query.source, line)) }
