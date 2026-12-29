package org.dr460nf1r3.dragoneye.core.dashboard.execution

import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Interpolation
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.MOST_SIGNS
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.TextBudget
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.language
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.source
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryPeriod
import org.dr460nf1r3.dragoneye.core.model.Outcome

// Equal texts need no memory of their own, but each one needs the time to write it.
private const val MOST_WRITTEN = 20 * MOST_SIGNS

/** The different queries for one data source. [isComplete] is false if some are missing because of their length. */
internal data class SourceQueries(
    val texts: List<String>,
    val isComplete: Boolean,
)

/** The queries of all panels that ask the data source with the [uid]. They are in the memory together. */
internal fun DashboardView.queriesOf(
    uid: String,
    period: QueryPeriod,
): SourceQueries {
    val kept = TextBudget()
    val written = TextBudget(MOST_WRITTEN)
    val texts = mutableSetOf<String>()
    val isComplete =
        resolved.rows
            .asSequence()
            .flatMap { it.panels }
            .flatMap { panel -> valuesFor(panel, period)?.let { textsOf(panel, uid, values = it) }.orEmpty() }
            .all { text ->
                val isNew = text !in texts
                val hasRoom = written.take(text) && (!isNew || kept.take(text))
                if (hasRoom) texts += text
                hasRoom
            }
    return SourceQueries(texts.toList(), isComplete)
}

private fun textsOf(
    panel: Panel,
    uid: String,
    values: Interpolation,
): Sequence<String> =
    panel.targets
        .asSequence()
        .filter { it.expression.isNotBlank() && values.source(it.sourceUid) == uid }
        .mapNotNull { (values.query(it.expression, it.language) as? Outcome.Success)?.value }
