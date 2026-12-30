package org.dr460nf1r3.dragoneye.feature.query.log

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLanguage
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog
import org.dr460nf1r3.dragoneye.core.query.log.withPast
import org.dr460nf1r3.dragoneye.core.query.log.withSaved
import org.dr460nf1r3.dragoneye.core.query.log.withoutPast
import org.dr460nf1r3.dragoneye.core.query.log.withoutSaved

/** One row of one of the two lists. */
@Immutable
internal sealed interface LoggedQuery : QueryLog.Entry {
    /** Different for each row of its list. */
    val key: String

    data class Past(
        val entry: QueryLog.Past,
    ) : LoggedQuery,
        QueryLog.Entry by entry {
        override val key: String = "$language ${mode?.name.orEmpty()} $expression"
    }

    data class Saved(
        val entry: QueryLog.Saved,
    ) : LoggedQuery,
        QueryLog.Entry by entry {
        override val key: String = entry.name
    }
}

/** What the console opens. The log has no period, so it is the default one. */
internal fun LoggedQuery.toConsoleQuery() =
    ConsoleQuery(expression = expression, mode = mode ?: ConsoleQuery.Mode.TABLE, language = language)

/** The log screen has only one view, so it writes no mode. */
internal val LoggedQuery.isForLines: Boolean get() = language == QueryLanguage.LOGQL && mode == null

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

private fun QueryLog.withFreeName(deleted: LoggedQuery.Saved): QueryLog {
    val name = deleted.entry.name
    return if (saved.any { it.name == name }) this else withSaved(deleted.entry)
}
