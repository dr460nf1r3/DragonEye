package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import org.dr460nf1r3.dragoneye.core.query.completion.Completion

private const val NONE = -1

/** The entry that a hardware keyboard has marked. The cursor stays in the editor. */
@Stable
internal class SuggestionChoice(
    private val entries: List<Completion>,
    private val isOpen: Boolean,
) {
    var index by mutableIntStateOf(NONE)
        private set

    /** True if the key was for the list or runs the query, so the editor does not get it. */
    fun handle(
        event: KeyEvent,
        actions: ConsoleActions,
    ): Boolean {
        val action = actionOf(event, actions)
        if (event.type == KeyEventType.KeyDown) action?.invoke()
        return action != null
    }

    private fun actionOf(
        event: KeyEvent,
        actions: ConsoleActions,
    ): (() -> Unit)? =
        when {
            event.isEnter && event.isCtrlPressed -> actions.onRun
            isOpen && event.key == Key.Escape -> actions.onCloseSuggestions
            entries.isEmpty() -> null
            else -> listAction(event, actions.onTake)
        }

    private fun listAction(
        event: KeyEvent,
        onTake: (Completion) -> Unit,
    ): (() -> Unit)? {
        val take = { onTake(entries[index.coerceAtLeast(0)]) }
        val next = { move(1) }
        val previous = { move(-1) }
        return when (event.key) {
            Key.DirectionDown -> next
            Key.DirectionUp -> previous
            Key.Tab -> take
            else -> take.takeIf { event.isEnter && index != NONE }
        }
    }

    private fun move(step: Int) {
        index = (index + step).coerceIn(entries.indices)
    }
}

private val KeyEvent.isEnter: Boolean get() = key == Key.Enter || key == Key.NumPadEnter
