package org.dr460nf1r3.dragoneye.feature.assistant.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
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
import org.dr460nf1r3.dragoneye.core.ui.choice.ListRow
import org.dr460nf1r3.dragoneye.core.ui.layout.SectionHeading
import org.dr460nf1r3.dragoneye.core.ui.layout.headingItem
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.assistant.R
import org.dr460nf1r3.dragoneye.feature.assistant.chat.turn.ProblemCard
import org.dr460nf1r3.dragoneye.feature.assistant.chat.turn.turnItems

/** The questions with their answers, or the first questions. The list follows the answer while its end is visible. */
@Composable
internal fun Conversation(
    state: ChatScreenState,
    actions: ChatActions,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize()) {
        AnswerNews(state)
        if (state.turns.isEmpty() && state.problem == null) {
            FirstQuestions(state, actions.onAsk)
        } else {
            key(state.chat) { Turns(state, actions) }
        }
    }
}

@Composable
private fun Turns(
    state: ChatScreenState,
    actions: ChatActions,
) {
    val list = rememberLazyListState()
    FollowEnd(list, state)
    LazyColumn(
        state = list,
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.partGap),
        modifier = Modifier.fillMaxSize(),
    ) {
        state.turns.forEachIndexed { index, turn ->
            turnItems(
                index = index,
                shown = turn,
                isLast = index == state.turns.lastIndex,
                state = state,
                actions = actions,
            )
        }
        state.problem?.let { problem -> item("problem") { ProblemCard(problem, actions) } }
    }
}

// A new question always scrolls to the end. A piece of an answer moves nothing after the user scrolled up, by hand or
// with a screen reader.
@Composable
private fun FollowEnd(
    list: LazyListState,
    state: ChatScreenState,
) {
    var isAtEnd by remember(state.turns.size) { mutableStateOf(true) }
    LaunchedEffect(list, state.turns.size) {
        var before = list.firstVisibleItemIndex to list.firstVisibleItemScrollOffset
        snapshotFlow { list.firstVisibleItemIndex to list.firstVisibleItemScrollOffset }.collect { place ->
            val isAbove =
                if (place.first == before.first) place.second < before.second else place.first < before.first
            if (!list.canScrollForward) {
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

@Composable
private fun FirstQuestions(
    state: ChatScreenState,
    onAsk: (String) -> Unit,
) {
    val questions = stringArrayResource(state.screen.firstQuestions)
    LazyColumn(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
        item("title") {
            SectionHeading(stringResource(R.string.assistant_chat_empty), Modifier.headingItem(isFirst = true))
        }
        itemsIndexed(questions) { index, question ->
            ListRow(
                onClick = { onAsk(question) },
                shapes = ListItemDefaults.segmentedShapes(index = index, count = questions.size),
                isEnabled = !state.isOffline && state.model != null,
            ) { Text(question) }
        }
    }
}
