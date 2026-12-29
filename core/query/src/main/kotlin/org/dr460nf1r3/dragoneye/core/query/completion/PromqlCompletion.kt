package org.dr460nf1r3.dragoneye.core.query.completion

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileOwners
import org.dr460nf1r3.dragoneye.core.model.ownerOf
import org.dr460nf1r3.dragoneye.core.model.then
import org.dr460nf1r3.dragoneye.core.query.MetricMetadata
import org.dr460nf1r3.dragoneye.core.query.PromqlCatalog
import org.dr460nf1r3.dragoneye.core.query.completion.Completion.Kind
import org.dr460nf1r3.dragoneye.core.query.promql.RangeModifier
import org.dr460nf1r3.dragoneye.core.query.promql.Situation
import org.dr460nf1r3.dragoneye.core.query.promql.SituationFinder
import java.util.concurrent.ConcurrentHashMap

/**
 * Offers what fits at the cursor of a query. Use one for all requests of a screen, because it keeps the descriptions of
 * the metrics.
 *
 * Ported from
 * `packages/grafana-prometheus/src/components/monaco-query-field/monaco-completion-provider/completions.ts`,
 * `packages/grafana-prometheus/src/components/monaco-query-field/monaco-completion-provider/data_provider.ts` and
 * from the file `monaco-completion-provider.ts` next to them, in the Prometheus plugin 13.2.5 of Grafana
 * (AGPL-3.0-only).
 */
public class PromqlCompletion(
    private val catalog: PromqlCatalog,
    private val owners: ProfileOwners,
) {
    private val metadata = ConcurrentHashMap<String, Map<String, MetricMetadata>>()

    /** The entries that have the typed text in them, and first those that start with it. */
    public suspend fun complete(
        profile: Profile,
        request: CompletionRequest,
    ): CompletionList {
        val situation =
            SituationFinder.find(request.query, request.cursor)
                ?: return CompletionList(start = request.cursor, end = request.cursor, entries = emptyList())
        val typed = TypedText.find(request, situation)
        val names = askStack(profile = profile, request = request, situation = situation, typed = typed)
        val all = known(situation, request.history) + (names as? Outcome.Success)?.value.orEmpty()
        val (first, later) =
            all
                .filter { it.label.contains(typed.text, ignoreCase = true) }
                .partition { it.label.startsWith(typed.text, ignoreCase = true) }
        return CompletionList(
            start = typed.start,
            end = typed.end,
            entries = first + later,
            error = (names as? Outcome.Failure)?.error,
        )
    }

    // The entries that need no request.
    private fun known(
        situation: Situation,
        history: List<String>,
    ): List<Completion> =
        when (situation) {
            is Situation.AfterSelector -> situation.modifiers.map(::modifierEntry)
            Situation.InDuration -> durations.map { entry(Kind.DURATION, it) }
            Situation.Empty -> history.take(MAX_HISTORY).map { entry(Kind.HISTORY, it) } + PromqlFunctions.all
            Situation.AtRoot, Situation.InFunction -> PromqlFunctions.all
            is Situation.LabelNames, is Situation.Grouping, is Situation.LabelValues -> emptyList()
        }

    private suspend fun askStack(
        profile: Profile,
        request: CompletionRequest,
        situation: Situation,
        typed: TypedText,
    ): Outcome<List<Completion>> =
        when (situation) {
            is Situation.AfterSelector, Situation.InDuration -> {
                Outcome.Success(emptyList())
            }

            Situation.Empty, Situation.AtRoot, Situation.InFunction -> {
                metrics(profile, request, typed)
            }

            is Situation.LabelNames -> {
                val selector = selectorOf(situation.metric, situation.others)
                val used = situation.others.map { it.name.removeSurrounding("\"") }
                catalog.labelNames(profile = profile, range = request.range, selector = selector).entries { names ->
                    (names - used.toSet() - METRIC_NAME).map { nameEntry(it, suffix = "=") }
                }
            }

            is Situation.Grouping -> {
                val selector = selectorOf(situation.metric, labels = emptyList())
                catalog.labelNames(profile = profile, range = request.range, selector = selector).entries { names ->
                    (names - METRIC_NAME).map { nameEntry(it, suffix = "") }
                }
            }

            is Situation.LabelValues -> {
                val label = situation.label.removeSurrounding("\"")
                val selector = selectorOf(situation.metric, situation.others)
                catalog
                    .labelValues(profile = profile, range = request.range, label = label, selector = selector)
                    .entries { values -> values.map { valueEntry(it, situation.isQuoted) } }
            }
        }

    // The metrics are a request, so a short word does not start one.
    private suspend fun metrics(
        profile: Profile,
        request: CompletionRequest,
        typed: TypedText,
    ): Outcome<List<Completion>> {
        val isTriggered = request.cursor > 0 && request.query[request.cursor - 1] in TRIGGERS
        val isLong = typed.text.isEmpty() || typed.text.length >= MIN_LENGTH
        if (!request.isManual && !isTriggered && !isLong) return Outcome.Success(emptyList())
        return catalog.metrics(profile, request.range, typed.text).then { names ->
            val known = descriptions(profile)
            Outcome.Success(names.map { metricEntry(it, known[it]) })
        }
    }

    // A list without descriptions is still useful, so an error is not one of the list.
    private suspend fun descriptions(profile: Profile): Map<String, MetricMetadata> {
        val owner = owners.ownerOf(profile) ?: return emptyMap()
        return metadata[owner]
            ?: when (val loaded = catalog.metadata(profile)) {
                is Outcome.Success -> loaded.value.also { metadata[owner] = it }
                is Outcome.Failure -> emptyMap()
            }
    }

    private companion object {
        const val MAX_HISTORY = 10
        const val MIN_LENGTH = 3
        const val TRIGGERS = "{,[(=~ \""
        val durations =
            listOf("\$__interval", "\$__range", "\$__rate_interval", "1m", "5m", "10m", "30m", "1h", "1d")
    }
}

private inline fun Outcome<List<String>>.entries(
    create: (List<String>) -> List<Completion>,
): Outcome<List<Completion>> = then { Outcome.Success(create(it)) }

private fun entry(
    kind: Kind,
    text: String,
    documentation: String = "",
) = Completion(kind = kind, label = text, insertion = text, documentation = documentation)

private fun modifierEntry(modifier: RangeModifier) =
    entry(Kind.KEYWORD, text = modifier.keyword, documentation = modifier.documentation)

private fun metricEntry(
    name: String,
    metadata: MetricMetadata?,
): Completion {
    val isPlain = isPlainName(name)
    val insertion = if (isPlain) name else "{\"${escaped(name)}\"}"
    return Completion(
        kind = Kind.METRIC,
        label = name,
        insertion = insertion,
        cursor = if (isPlain) insertion.length else insertion.length - 1,
        detail = metadata?.type.orEmpty(),
        documentation = metadata?.help.orEmpty(),
    )
}

private fun nameEntry(
    name: String,
    suffix: String,
): Completion {
    val text = if (isPlainName(name)) name else "\"${escaped(name)}\""
    return Completion(
        kind = Kind.LABEL_NAME,
        label = name,
        insertion = text + suffix,
        isOpen = suffix.isNotEmpty(),
    )
}

private fun valueEntry(
    value: String,
    isQuoted: Boolean,
): Completion {
    val text = escaped(value)
    return Completion(kind = Kind.LABEL_VALUE, label = value, insertion = if (isQuoted) text else "\"$text\"")
}
