package org.dr460nf1r3.dragoneye.core.ui.input

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow

/**
 * The state of a field whose caller keeps the text. A field with a value is deprecated in Compose. The state is not
 * saveable, because the caller decides which text comes back.
 */
@Composable
internal fun rememberSyncedState(
    value: String,
    onValueChange: (String) -> Unit,
): TextFieldState {
    val synced = remember { SyncedText(value) }
    val report by rememberUpdatedState(onValueChange)
    LaunchedEffect(synced) { synced.collectTyped { report(it) } }
    SideEffect(synced, value) { synced.receive(value) }
    return synced.state
}

/** The caller gives each text back, maybe only after the next key. Such an answer must not remove this key. */
private class SyncedText(
    start: String,
) {
    val state = TextFieldState(start)
    private var known = start
    private val unanswered = mutableListOf<String>()

    suspend fun collectTyped(report: (String) -> Unit) {
        snapshotFlow { state.text.toString() }.collect { text ->
            if (text != known) {
                known = text
                unanswered += text
                report(text)
            }
        }
    }

    fun receive(value: String) {
        val answered = unanswered.lastIndexOf(value)
        if (answered >= 0) {
            unanswered.subList(fromIndex = 0, toIndex = answered + 1).clear()
        } else if (value != state.text.toString()) {
            unanswered.clear()
            known = value
            state.setTextAndPlaceCursorAtEnd(value)
        }
    }
}
