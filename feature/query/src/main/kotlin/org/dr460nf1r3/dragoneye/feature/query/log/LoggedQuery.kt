package org.dr460nf1r3.dragoneye.feature.query.log

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog
import org.dr460nf1r3.dragoneye.core.query.log.withRun
import org.dr460nf1r3.dragoneye.core.query.log.withSaved
import org.dr460nf1r3.dragoneye.core.query.log.withoutHistory
import org.dr460nf1r3.dragoneye.core.query.log.withoutPast
import org.dr460nf1r3.dragoneye.core.query.log.withoutSaved

/** One row of one of the two lists. */
@Immutable
internal sealed interface LoggedQuery {
    /** What the console opens. The log has no period, so it is the default one. */
    val query: ConsoleQuery

    /** Different for each row of its list. */
    val key: String

    data class Past(
        val entry: QueryLog.Past,
    ) : LoggedQuery {
        override val query: ConsoleQuery = ConsoleQuery(entry.expression, entry.mode)
        override val key: String = "${entry.mode} ${entry.expression}"
    }

    data class Saved(
        val entry: QueryLog.Saved,
    ) : LoggedQuery {
        override val query: ConsoleQuery = ConsoleQuery(entry.expression, entry.mode)
        override val key: String = entry.name
    }
}

internal fun QueryLog.without(deleted: LoggedQuery): QueryLog =
    when (deleted) {
        is LoggedQuery.Past -> withoutPast(deleted.entry)
        is LoggedQuery.Saved -> withoutSaved(deleted.entry.name)
    }

/** Queries can be new since the deletion. They stay, also if one of them takes the place of the [deleted] one. */
internal fun QueryLog.withAgain(deleted: LoggedQuery): QueryLog =
    when (deleted) {
        is LoggedQuery.Past -> withPast(deleted.entry)
        is LoggedQuery.Saved -> withFreeName(deleted)
    }

// All runs in the order of their time, so the rules of the log for its order and its length also hold here.
private fun QueryLog.withPast(entry: QueryLog.Past): QueryLog =
    (past + entry).sortedBy { it.ranAt }.fold(withoutHistory()) { log, run ->
        log.withRun(ConsoleQuery(run.expression, run.mode), run.ranAt)
    }

private fun QueryLog.withFreeName(deleted: LoggedQuery.Saved): QueryLog {
    val name = deleted.entry.name
    return if (saved.any { it.name == name }) this else withSaved(name, deleted.query)
}
