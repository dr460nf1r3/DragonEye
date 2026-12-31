package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.queryview.KeptState
import org.dr460nf1r3.dragoneye.feature.query.navigation.ShownQuery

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
        val kept: KeptState = KeptState(),
        /** False for a LogQL query if the profile has no Loki data source. */
        val hasSource: Boolean = true,
    ) : ConsoleState
}

/** Another user or the end of a session empties the screen, so it says without a run why Grafana has no answer. */
internal fun ConsoleState.signedOut(): ConsoleState =
    if (this is ConsoleState.Open && result == ConsoleResult()) {
        copy(result = ConsoleResult(problem = StackError.SignedOut))
    } else {
        this
    }

/** Null for an empty editor. */
internal fun ConsoleState.shown(): ShownQuery? =
    (this as? ConsoleState.Open)?.query?.takeIf { it.expression.isNotBlank() }?.let(::ShownQuery)
