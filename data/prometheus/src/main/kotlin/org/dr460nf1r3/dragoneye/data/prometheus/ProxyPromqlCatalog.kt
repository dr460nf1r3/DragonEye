package org.dr460nf1r3.dragoneye.data.prometheus

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.auth.pathSegment
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.model.then
import org.dr460nf1r3.dragoneye.core.query.MetricMetadata
import org.dr460nf1r3.dragoneye.core.query.PromqlCatalog

/** Asks the Prometheus of a profile for the names that a query can have. */
public class ProxyPromqlCatalog(
    private val http: AuthenticatedHttp,
    private val threads: ParserThreads,
) : PromqlCatalog {
    override suspend fun metrics(
        profile: Profile,
        range: TimeRange,
        search: String,
    ): Outcome<List<String>> {
        val pattern = ".*${Regex.escape(search)}.*".replace(oldValue = "\\", newValue = "\\\\")
        val selector = if (search.isEmpty()) null else "{__name__=~\"$pattern\"}"
        return labelValues(profile = profile, range = range, label = "__name__", selector = selector)
    }

    override suspend fun labelNames(
        profile: Profile,
        range: TimeRange,
        selector: String?,
    ): Outcome<List<String>> =
        names(PrometheusApi(http, threads, profile), "labels", PrometheusApi.filterOf(listOfNotNull(selector), range))

    override suspend fun labelValues(
        profile: Profile,
        range: TimeRange,
        label: String,
        selector: String?,
    ): Outcome<List<String>> =
        names(
            PrometheusApi(http, threads, profile),
            "label/${pathSegment(label)}/values",
            PrometheusApi.filterOf(listOfNotNull(selector), range),
        )

    override suspend fun metadata(profile: Profile): Outcome<Map<String, MetricMetadata>> =
        PrometheusApi(http, threads, profile)
            .get("api/v1/metadata", listOf("limit_per_metric" to "1")) { answer ->
                PrometheusAnswerParser.data(answer, metadataFormat).then { metrics ->
                    Outcome.Success(metrics.mapNotNull(::entryOf).toMap())
                }
            }

    private suspend fun names(
        api: PrometheusApi,
        endpoint: String,
        filter: List<Pair<String, String>>,
    ): Outcome<List<String>> {
        val limit = "limit" to PromqlCatalog.LIMIT.toString()
        return api.get("api/v1/$endpoint", filter + limit, PrometheusAnswerParser::names)
    }

    private fun entryOf(entry: Map.Entry<String, List<WireMetadata>>): Pair<String, MetricMetadata>? =
        entry.value.firstOrNull()?.let { entry.key to MetricMetadata(type = it.type, help = it.help) }

    @Serializable
    private data class WireMetadata(
        val type: String = "",
        val help: String = "",
    )

    private companion object {
        val metadataFormat = MapSerializer(String.serializer(), ListSerializer(WireMetadata.serializer()))
    }
}
