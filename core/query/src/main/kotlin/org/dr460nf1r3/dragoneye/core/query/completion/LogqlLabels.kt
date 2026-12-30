package org.dr460nf1r3.dragoneye.core.query.completion

import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.logs.LogSource
import org.dr460nf1r3.dragoneye.core.logs.logql.BuilderQuery
import org.dr460nf1r3.dragoneye.core.logs.logql.LogqlPlace
import org.dr460nf1r3.dragoneye.core.logs.logql.isLabelName
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** The labels that Loki has to list. */
internal data class LogqlLabels(
    val matchers: List<LabelMatcher>,
    /** The label with the values. Null for the names. */
    val name: String? = null,
    /** Null for a text that cannot be at this place. */
    val entry: (String) -> Completion?,
)

internal fun labelsAt(place: LogqlPlace): LogqlLabels? =
    when (place) {
        LogqlPlace.Stream -> {
            LogqlLabels(emptyList()) { name -> nameIn(name, suffix = "=")?.inBraces() }
        }

        is LogqlPlace.LabelNames -> {
            val used = place.others.map { it.name }
            LogqlLabels(place.others) { name -> if (name in used) null else nameIn(name, suffix = "=") }
        }

        is LogqlPlace.Grouping -> {
            LogqlLabels(place.matchers) { name -> nameIn(name, suffix = "") }
        }

        is LogqlPlace.LabelValues -> {
            LogqlLabels(place.others, place.label) { value -> valueEntry(value, isQuoted = false) }
        }

        LogqlPlace.Empty, LogqlPlace.Calculation, LogqlPlace.Range -> {
            null
        }

        is LogqlPlace.AfterPipe, is LogqlPlace.AfterStage -> {
            null
        }
    }

// LogQL has no quotes for a name, so a name that needs them cannot be in a query.
private fun nameIn(
    name: String,
    suffix: String,
): Completion? = if (isLabelName(name)) nameEntry(name, suffix) else null

private fun Completion.inBraces() = copy(insertion = "{$insertion}", cursor = insertion.length + 1)

/** Null if there is no data source to ask. */
internal suspend fun LogSource.entriesFor(
    labels: LogqlLabels,
    profile: Profile,
    request: CompletionRequest,
): Outcome<List<Completion>>? {
    val source = request.source ?: profile.lokiUid ?: return null
    val selector = BuilderQuery(labels.matchers).takeIf { it.isRunnable }?.toString()
    val answer =
        if (labels.name == null) {
            labelNames(profile = profile, source = source, range = request.range, selector = selector)
        } else {
            labelValues(
                profile = profile,
                source = source,
                label = labels.name,
                range = request.range,
                selector = selector,
            )
        }
    return answer.entries { it.mapNotNull(labels.entry) }
}
