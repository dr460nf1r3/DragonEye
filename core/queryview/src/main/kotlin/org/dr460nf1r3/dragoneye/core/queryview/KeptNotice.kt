package org.dr460nf1r3.dragoneye.core.queryview

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.model.StackError

/** What happened to a query that the phone should keep. */
@Immutable
public sealed interface KeptNotice {
    public data class Saved(
        val name: String,
    ) : KeptNotice

    /** The query is not in the history or not in the saved queries. */
    public data class NotKept(
        val error: StackError,
    ) : KeptNotice
}
