package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.model.StackError

/** What happened to a query that the phone should keep. */
@Immutable
internal sealed interface ConsoleNotice {
    data class Saved(
        val name: String,
    ) : ConsoleNotice

    /** The query is not in the history or not in the saved queries. */
    data class NotKept(
        val error: StackError,
    ) : ConsoleNotice
}
