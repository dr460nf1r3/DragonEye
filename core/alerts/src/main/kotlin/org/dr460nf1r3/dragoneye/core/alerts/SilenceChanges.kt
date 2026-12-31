package org.dr460nf1r3.dragoneye.core.alerts

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError

/** Counts the writes of the app, so each visible list of alerts or silences loads the new state at once. */
public class SilenceChanges {
    private val writes = MutableStateFlow(0)

    public val count: StateFlow<Int> = writes.asStateFlow()

    public fun add() {
        writes.update { it + 1 }
    }

    /** Counts a write only if the server has it or can have it. */
    public fun add(outcome: Outcome<*>) {
        if (outcome is Outcome.Success || outcome == Outcome.Failure(StackError.AnswerLost)) add()
    }
}
