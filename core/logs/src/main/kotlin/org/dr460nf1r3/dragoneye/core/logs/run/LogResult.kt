package org.dr460nf1r3.dragoneye.core.logs.run

import org.dr460nf1r3.dragoneye.core.logs.LogPaging
import org.dr460nf1r3.dragoneye.core.logs.LogQuery
import org.dr460nf1r3.dragoneye.core.logs.line.KeyedLine
import org.dr460nf1r3.dragoneye.core.model.StackError

/** The last answer stays while the next query runs and also if it fails. */
public data class LogResult(
    val answer: Answer? = null,
    val isRunning: Boolean = false,
    /** Why the last run has no lines. */
    val problem: StackError? = null,
    val isLoadingOlder: Boolean = false,
    /** Why the list does not continue at its end. */
    val olderProblem: StackError? = null,
) {
    public data class Answer(
        val query: LogQuery,
        val paging: LogPaging,
        /** The lines of the [paging]. */
        val lines: List<KeyedLine>,
        /** Each run has another one. An older page keeps it. */
        val number: Int,
    ) {
        public val hasOlder: Boolean
            get() = paging.next != null
    }
}
