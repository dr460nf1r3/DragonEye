package org.dr460nf1r3.dragoneye.feature.assistant.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.choice.ListRow
import org.dr460nf1r3.dragoneye.core.ui.layout.Section
import org.dr460nf1r3.dragoneye.core.ui.layout.belowBar
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.assistant.R
import org.dr460nf1r3.dragoneye.feature.assistant.chat.turn.ProblemCard
import org.dr460nf1r3.dragoneye.feature.assistant.chat.turn.turnItems

/**
 * The questions with their answers, or the first questions. A chat with a [top] starts there. The list follows the
 * answer while its end is visible.
 */
@Composable
internal fun Conversation(
    state: ChatScreenState,
    actions: ChatActions,
    modifier: Modifier = Modifier,
    top: ConversationTop? = null,
) {
    Box(modifier.fillMaxSize()) {
        AnswerNews(state)
        if (top == null && state.turns.isEmpty() && state.problem == null) {
            LazyColumn { firstQuestions(state, actions.onAsk) }
        } else {
            key(state.chat) { Turns(state, actions, top) }
        }
    }
}

@Composable
private fun Turns(
    state: ChatScreenState,
    actions: ChatActions,
    top: ConversationTop?,
) {
    val list = rememberLazyListState()
    val unasked = top?.unasked ?: 0
    FollowEnd(list, state, unasked)
    if (top != null) ShowTop(list, top.isOpen)
    LazyColumn(
        state = list,
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.partGap),
        contentPadding = PaddingValues(bottom = if (top == null) 0.dp else MaterialTheme.spacing.partGap),
        modifier = Modifier.fillMaxSize().belowBar(list),
    ) {
        top?.run { items() }
        state.turns.forEachIndexed { index, turn ->
            turnItems(
                index = index,
                shown = turn,
                isLast = index == state.turns.lastIndex,
                state = state,
                actions = actions,
                hasQuestion = index >= unasked,
            )
        }
        state.problem?.let { problem -> item("problem") { ProblemCard(problem, actions) } }
    }
}

@Composable
private fun ShowTop(
    list: LazyListState,
    isOpen: Boolean,
) {
    var isShown by remember { mutableStateOf(isOpen) }
    LaunchedEffect(list, isOpen) {
        if (isOpen && !isShown) list.scrollToItem(0)
        isShown = isOpen
    }
}

// A new question always scrolls to the end. A piece of an answer moves nothing after the user scrolled up, by hand or
// with a screen reader. A chat that has only the answer of an investigation starts at its top.
@Composable
private fun FollowEnd(
    list: LazyListState,
    state: ChatScreenState,
    unasked: Int,
) {
    val isAsked = state.turns.size > unasked || state.problem != null
    var isAtEnd by remember(state.turns.size, isAsked) { mutableStateOf(isAsked) }
    LaunchedEffect(list, state.turns.size, isAsked) {
        var before = list.firstVisibleItemIndex to list.firstVisibleItemScrollOffset
        snapshotFlow { list.firstVisibleItemIndex to list.firstVisibleItemScrollOffset }.collect { place ->
            val isAbove =
                if (place.first == before.first) place.second < before.second else place.first < before.first
            if (!list.canScrollForward && list.layoutInfo.totalItemsCount > 0) {
                isAtEnd = true
            } else if (isAbove) {
                isAtEnd = false
            }
            before = place
        }
    }
    LaunchedEffect(state.turns, state.problem, isAtEnd) {
        val last = list.layoutInfo.totalItemsCount - 1
        if (isAtEnd && last >= 0) list.scrollToItem(index = last, scrollOffset = Int.MAX_VALUE / 2)
    }
}

/** Questions for the screen of the [state], under a heading. */
internal fun LazyListScope.firstQuestions(
    state: ChatScreenState,
    onAsk: (String) -> Unit,
) {
    item("first questions") {
        val questions = stringArrayResource(state.screen.firstQuestions)
        Section(stringResource(R.string.assistant_chat_empty), itemGap = ListItemDefaults.SegmentedGap) {
            questions.forEachIndexed { index, question ->
                ListRow(
                    onClick = { onAsk(question) },
                    shapes = ListItemDefaults.segmentedShapes(index = index, count = questions.size),
                    isEnabled = !state.isOffline && state.model != null,
                ) { Text(question) }
            }
        }
    }
}
