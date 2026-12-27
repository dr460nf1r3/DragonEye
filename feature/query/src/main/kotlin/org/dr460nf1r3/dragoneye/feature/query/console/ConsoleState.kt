package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery

@Immutable
internal sealed interface ConsoleState {
    data object Loading : ConsoleState

    data object NoProfile : ConsoleState

    data class Open(
        /** What the editor and the buttons show. The result can be from another query. */
        val query: ConsoleQuery,
        /** Of the [query] at the current time. */
        val period: TimeRange,
        val suggestions: Suggestions? = null,
        val result: ConsoleResult = ConsoleResult(),
        /** The names of the saved queries, which a new one can replace. */
        val savedNames: Set<String> = emptySet(),
        /** Until its message is gone. */
        val notice: ConsoleNotice? = null,
    ) : ConsoleState
}
