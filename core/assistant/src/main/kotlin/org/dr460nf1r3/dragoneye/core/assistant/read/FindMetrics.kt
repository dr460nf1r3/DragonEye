package org.dr460nf1r3.dragoneye.core.assistant.read

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.assistant.tool.LAST_HOUR
import org.dr460nf1r3.dragoneye.core.assistant.tool.Listing
import org.dr460nf1r3.dragoneye.core.assistant.tool.Meaning
import org.dr460nf1r3.dragoneye.core.assistant.tool.NOW
import org.dr460nf1r3.dragoneye.core.assistant.tool.PreparedCall
import org.dr460nf1r3.dragoneye.core.assistant.tool.ResultSize
import org.dr460nf1r3.dragoneye.core.assistant.tool.TIME_MEANING
import org.dr460nf1r3.dragoneye.core.assistant.tool.Tool
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolAnswer
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.assistant.tool.orFail
import org.dr460nf1r3.dragoneye.core.assistant.tool.periodOf
import org.dr460nf1r3.dragoneye.core.assistant.tool.shortLine
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.query.PromqlCatalog

internal class FindMetrics(
    private val catalog: PromqlCatalog,
    private val moments: Moments,
) : Tool<FindMetrics.Input>(
        ToolName.FIND_METRICS,
        Input.serializer(),
        "Finds names for a PromQL query. With `search`, it gives metrics with their type and help. With `selector`, " +
            "it gives the labels of its series. With `label`, it gives the values of this label.",
    ) {
    override suspend fun prepare(
        profile: Profile,
        input: Input,
    ): PreparedCall {
        val range = moments.periodOf(TimeWindow(from = input.from, to = NOW))
        return PreparedCall(listOfNotNull(input.search, input.selector, input.label).joinToString()) {
            when {
                input.label != null -> {
                    val values =
                        catalog
                            .labelValues(
                                profile = profile,
                                range = range,
                                label = input.label,
                                selector = input.selector,
                            )
                    Listing<String>(ResultSize.Unit.VALUES, line = ::shortLine).answer(values.orFail())
                }

                input.selector != null -> {
                    val labels = catalog.labelNames(profile, range, input.selector).orFail()
                    Listing<String>(ResultSize.Unit.LABELS, line = ::shortLine).answer(labels)
                }

                else -> {
                    metrics(profile, range, input.search.orEmpty())
                }
            }
        }
    }

    // The names are useful without the metadata, so a failure of the second request is no failure of the tool.
    private suspend fun metrics(
        profile: Profile,
        range: TimeRange,
        search: String,
    ): ToolAnswer {
        val names = catalog.metrics(profile, range, search).orFail()
        val metadata = (catalog.metadata(profile) as? Outcome.Success)?.value.orEmpty()
        val listing =
            Listing<String>(ResultSize.Unit.METRICS) { name ->
                name + metadata[name]?.let { " (${it.type}): ${shortLine(it.help)}" }.orEmpty()
            }
        return listing.answer(names, hasMore = names.size >= PromqlCatalog.LIMIT)
    }

    @Serializable
    data class Input(
        @Meaning("A part of the name of a metric, for example `cpu`.")
        val search: String? = null,
        @Meaning("A metric or a selector, for example `node_load1` or `{job=\"node\"}`.")
        val selector: String? = null,
        @Meaning("The name of a label. The selector limits its values.")
        val label: String? = null,
        @Meaning("Only series since this time. $TIME_MEANING")
        val from: String = LAST_HOUR,
    )
}
