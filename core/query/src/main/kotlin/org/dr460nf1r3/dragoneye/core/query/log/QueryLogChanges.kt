package org.dr460nf1r3.dragoneye.core.query.log

import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import java.time.Instant

private const val MAX_PAST = 100

/** Call it when the user runs a query, also if the query fails. The oldest query makes room for the new one. */
public fun QueryLog.withRun(
    query: ConsoleQuery,
    at: Instant,
): QueryLog {
    val expression = query.expression.trim()
    val others = past.filterNot { it.expression == expression && it.mode == query.mode }
    val added = QueryLog.Past(expression, query.mode, at)
    return if (expression.isEmpty()) this else copy(past = (listOf(added) + others).take(MAX_PAST))
}

/** A query with the same name is replaced. Nothing changes if the name or the expression is blank. */
public fun QueryLog.withSaved(
    name: String,
    query: ConsoleQuery,
): QueryLog {
    val added = QueryLog.Saved(name = name.trim(), expression = query.expression.trim(), mode = query.mode)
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
