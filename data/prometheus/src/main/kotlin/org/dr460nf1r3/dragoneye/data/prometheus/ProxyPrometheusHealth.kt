package org.dr460nf1r3.dragoneye.data.prometheus

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.health.AlertmanagerMetrics
import org.dr460nf1r3.dragoneye.core.health.ConfigurationReload
import org.dr460nf1r3.dragoneye.core.health.PrometheusHealth
import org.dr460nf1r3.dragoneye.core.health.PrometheusHealth.Runtime
import org.dr460nf1r3.dragoneye.core.health.PrometheusHealth.Share
import org.dr460nf1r3.dragoneye.core.health.PrometheusHealth.Storage
import org.dr460nf1r3.dragoneye.core.health.PrometheusHealthSource
import org.dr460nf1r3.dragoneye.core.health.Reading
import org.dr460nf1r3.dragoneye.core.health.toReading
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then
import org.dr460nf1r3.dragoneye.core.query.rule.Rule
import org.dr460nf1r3.dragoneye.core.query.target.ScrapeTarget
import java.time.Instant
import kotlin.math.roundToLong

/** Reads the status of Prometheus from its own API, and the metrics of Alertmanager with queries. */
public class ProxyPrometheusHealth(
    private val http: AuthenticatedHttp,
    private val threads: ParserThreads,
) : PrometheusHealthSource {
    private val targets = ProxyTargetSource(http, threads)
    private val rules = ProxyRuleSource(http, threads)

    override suspend fun health(profile: Profile): PrometheusHealth =
        coroutineScope {
            val api = PrometheusApi(http, threads, profile)
            val version = async { version(api) }
            val runtime = async { runtime(api) }
            val storage = async { storage(api) }
            val targets = async { targets(profile) }
            val rules = async { rules(profile) }
            PrometheusHealth(
                version = version.await(),
                runtime = runtime.await(),
                storage = storage.await(),
                targets = targets.await(),
                rules = rules.await(),
            )
        }

    override suspend fun alertmanager(profile: Profile): AlertmanagerMetrics =
        coroutineScope {
            val api = PrometheusApi(http, threads, profile)
            val configuration = async { configuration(api) }
            val failures = async { failures(api) }
            AlertmanagerMetrics(configuration.await(), failures.await())
        }

    private suspend fun version(api: PrometheusApi): Reading<String> =
        api
            .get("api/v1/status/buildinfo") { PrometheusAnswerParser.data(it, WireBuild.serializer()) }
            .then { Outcome.Success(it.version) }
            .toReading()

    private suspend fun runtime(api: PrometheusApi): Reading<Runtime> =
        api
            .get("api/v1/status/runtimeinfo") { PrometheusAnswerParser.data(it, WireRuntime.serializer()) }
            .then { Outcome.Success(it.toRuntime()) }
            .toReading()

    // Only the metrics of the server itself have the size. A query could also find those of another Prometheus.
    private suspend fun storage(api: PrometheusApi): Reading<Storage> {
        val answer = api.get("metrics") { Outcome.Success(PlainMetricsParser.parse(it.body, SIZES + SERIES)) }
        val metrics =
            when (answer) {
                is Outcome.Failure -> return answer.toReading()
                is Outcome.Success -> answer.value
            }
        val series = metrics[SERIES]
        return if (series == null) {
            Reading.NotAvailable
        } else {
            Reading.Known(Storage(series.toLong(), bytes = SIZES.sumOf { metrics[it] ?: 0.0 }.toLong()))
        }
    }

    private suspend fun targets(profile: Profile): Reading<Share> =
        targets
            .targets(profile)
            .then { all -> Outcome.Success(shareOf(all) { it.health == ScrapeTarget.Health.DOWN }) }
            .toReading()

    private suspend fun rules(profile: Profile): Reading<Share> =
        rules
            .withoutAlerts(profile)
            .then { groups -> Outcome.Success(groups.flatMap { it.rules }) }
            .then { all -> Outcome.Success(shareOf(all) { it.evaluation.health == Rule.Health.ERROR }) }
            .toReading()

    private fun <T> shareOf(
        all: List<T>,
        isFailed: (T) -> Boolean,
    ) = Share(failed = all.count(isFailed), total = all.size)

    // With more than one Alertmanager, the one with the oldest configuration counts.
    private suspend fun configuration(api: PrometheusApi): Reading<ConfigurationReload> =
        read(api, "min by (__name__) ({__name__=~\"$RELOADED|$RELOADED_AT\"})") { samples ->
            val values = samples.associate { it.metric["__name__"] to it.number }
            val loadedAt = values[RELOADED_AT]
            val state = values[RELOADED]
            if (state == null || loadedAt == null) {
                null
            } else {
                ConfigurationReload(isSuccessful = state == 1.0, Instant.ofEpochSecond(loadedAt.toLong()))
            }
        }

    // Each integration has a series from the start, so no series means that nothing scrapes Alertmanager.
    private suspend fun failures(api: PrometheusApi): Reading<List<AlertmanagerMetrics.Failures>> {
        val period = "${AlertmanagerMetrics.FAILURE_HOURS}h"
        val query = "sum by (integration) (increase(alertmanager_notifications_failed_total[$period]))"
        return read(api, query) { samples ->
            val failed = samples.filter { it.number > 0 }.sortedByDescending { it.number }
            failed.map { sample ->
                AlertmanagerMetrics.Failures(
                    integration = sample.metric["integration"].orEmpty(),
                    count = sample.number.roundToLong().coerceAtLeast(1),
                )
            }
        }
    }

    private suspend fun <T : Any> read(
        api: PrometheusApi,
        expression: String,
        convert: (List<WireVector.Sample>) -> T?,
    ): Reading<T> =
        when (
            val answer =
                api.query("query" to expression) { PrometheusAnswerParser.data(it, WireVector.serializer()) }
        ) {
            is Outcome.Failure -> {
                answer.toReading()
            }

            is Outcome.Success -> {
                val value = if (answer.value.result.isEmpty()) null else convert(answer.value.result)
                if (value == null) Reading.NotAvailable else Reading.Known(value)
            }
        }

    @Serializable
    private data class WireBuild(
        val version: String,
    )

    @Serializable
    private data class WireRuntime(
        @Serializable(PrometheusTime::class)
        private val startTime: Instant,
        @SerialName("reloadConfigSuccess")
        private val isReloaded: Boolean,
        @Serializable(PrometheusTime::class)
        private val lastConfigTime: Instant,
        private val corruptionCount: Int = 0,
        private val storageRetention: String = "",
    ) {
        fun toRuntime() =
            Runtime(
                startedAt = startTime,
                configuration = ConfigurationReload(isReloaded, lastConfigTime),
                retention = storageRetention,
                corruptions = corruptionCount,
            )
    }

    private companion object {
        const val RELOADED = "alertmanager_config_last_reload_successful"
        const val RELOADED_AT = "alertmanager_config_last_reload_success_timestamp_seconds"
        const val SERIES = "prometheus_tsdb_head_series"
        val SIZES =
            setOf(
                "prometheus_tsdb_storage_blocks_bytes",
                "prometheus_tsdb_wal_storage_size_bytes",
                "prometheus_tsdb_head_chunks_storage_size_bytes",
            )
    }
}
