package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.time.ZoneId

private val TWO_PANES = 720.dp
private val EDITOR_WIDTH = 360.dp
private val MIN_RESULT = 320.dp
private val EDGE = 16.dp

/** The result is below the editor, and next to it on a wide window, which also has little height on a phone. */
@Composable
internal fun ConsolePanes(
    state: ConsoleState.Open,
    text: TextFieldState,
    zone: ZoneId,
    actions: ConsoleActions,
    modifier: Modifier = Modifier,
) {
    val place = remember { CursorPlace() }
    val list = state.suggestions?.takeIf { it.isVisible }?.list
    val choice = remember(list) { SuggestionChoice(list?.entries.orEmpty(), isOpen = list != null) }
    val editor: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = EDGE)) {
            QueryEditor(
                text = text,
                place = place,
                choice = choice,
                isListOpen = list != null,
                actions = actions,
            )
            QueryControls(query = state.query, isRunning = state.result.isRunning, actions = actions)
        }
    }
    val result: @Composable (Modifier) -> Unit = { inner ->
        ResultPane(result = state.result, query = state.query, zone = zone, actions = actions, modifier = inner)
    }
    Box(modifier.fillMaxSize().padding(horizontal = EDGE)) {
        BoxWithConstraints(with(place) { Modifier.cursorArea() }) {
            if (maxWidth >= TWO_PANES) {
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    Column(Modifier.width(EDITOR_WIDTH).verticalScroll(rememberScrollState())) { editor() }
                    result(Modifier.weight(1f).fillMaxHeight().padding(bottom = EDGE))
                }
            } else {
                EditorAboveResult(height = maxHeight - EDGE, editor = editor, result = { result(Modifier) })
            }
        }
        if (list != null) {
            Box(Modifier.belowCursor { place.below(text.selection.end) }) {
                SuggestionList(list = list, chosen = choice.index, onTake = actions.onTake)
            }
        }
    }
}

// The result fills the height that the editor leaves. If that is too little for a chart, the screen scrolls.
@Composable
private fun EditorAboveResult(
    height: Dp,
    editor: @Composable () -> Unit,
    result: @Composable () -> Unit,
) {
    Layout(
        contents = listOf(editor, result),
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = EDGE),
    ) { (editors, results), constraints ->
        val above = editors.map { it.measure(constraints.copy(minHeight = 0)) }
        val top = above.sumOf { it.height }
        val rest = (height.roundToPx() - top).coerceAtLeast(MIN_RESULT.roundToPx())
        val below = results.map { it.measure(constraints.copy(minHeight = rest, maxHeight = rest)) }
        layout(width = constraints.maxWidth, height = top + rest) {
            above.forEach { it.place(x = 0, y = 0) }
            below.forEach { it.place(x = 0, y = top) }
        }
    }
}
