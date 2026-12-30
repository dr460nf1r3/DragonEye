package org.dr460nf1r3.dragoneye.core.query.log

import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import java.time.Instant

private const val MAX_PAST = 100

/** Call it when the user runs a query, also if the query fails. The oldest query makes room for the new one. */
public fun QueryLog.withRun(
    query: ConsoleQuery,
    at: Instant,
): QueryLog =
    withNewest(
        QueryLog.Past(expression = query.expression.trim(), mode = query.mode, ranAt = at, language = query.language),
    )

/** The same as [withRun] for a LogQL query that gives lines. */
public fun QueryLog.withLogRun(
    expression: String,
    at: Instant,
): QueryLog =
    withNewest(QueryLog.Past(expression = expression.trim(), mode = null, ranAt = at, language = QueryLanguage.LOGQL))

/** Puts an entry back that was deleted. A newer run of the same query stays. */
public fun QueryLog.withPast(entry: QueryLog.Past): QueryLog =
    (past + entry).sortedBy { it.ranAt }.fold(withoutHistory()) { log, run -> log.withNewest(run) }

/** A query with the same name is replaced. Nothing changes if the name or the expression is blank. */
public fun QueryLog.withSaved(
    name: String,
    query: ConsoleQuery,
): QueryLog =
    withSaved(
        QueryLog.Saved(name = name, expression = query.expression, mode = query.mode, language = query.language),
    )

/** The same as [withSaved] for a LogQL query that gives lines. A name is for one query, in whichever language. */
public fun QueryLog.withSavedLogs(
    name: String,
    expression: String,
): QueryLog =
    withSaved(QueryLog.Saved(name = name, expression = expression, mode = null, language = QueryLanguage.LOGQL))

public fun QueryLog.withSaved(entry: QueryLog.Saved): QueryLog {
    val added = entry.copy(name = entry.name.trim(), expression = entry.expression.trim())
    val all = saved.filterNot { it.name == added.name } + added
    return if (added.name.isEmpty() || added.expression.isEmpty()) {
        this
    } else {
        copy(saved = all.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }))
    }
}

public fun QueryLog.withoutPast(entry: QueryLog.Past): QueryLog = copy(past = past - entry)

public fun QueryLog.withoutHistory(): QueryLog = copy(past = emptyList())

public fun QueryLog.withoutSaved(name: String): QueryLog = copy(saved = saved.filterNot { it.name == name })

private fun QueryLog.withNewest(run: QueryLog.Past): QueryLog {
    val others = past.filterNot { it.copy(ranAt = run.ranAt) == run }
    return if (run.expression.isEmpty()) this else copy(past = (listOf(run) + others).take(MAX_PAST))
}
