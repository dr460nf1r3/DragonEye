package org.dr460nf1r3.dragoneye.data.prometheus

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then
import org.dr460nf1r3.dragoneye.core.query.target.ScrapeTarget
import org.dr460nf1r3.dragoneye.core.query.target.ScrapeTarget.Health
import org.dr460nf1r3.dragoneye.core.query.target.TargetSource
import java.time.Instant
import kotlin.time.Duration.Companion.seconds

public class ProxyTargetSource(
    private val http: AuthenticatedHttp,
    private val threads: ParserThreads,
) : TargetSource {
    override suspend fun targets(profile: Profile): Outcome<List<ScrapeTarget>> =
        PrometheusApi(http, threads, profile)
            .get("api/v1/targets", listOf("state" to "active")) { answer ->
                PrometheusAnswerParser.data(answer, WireTargets.serializer()).then { targets ->
                    Outcome.Success(targets.activeTargets.map(::targetOf))
                }
            }

    private fun targetOf(target: WireTarget) =
        ScrapeTarget(
            pool = target.scrapePool,
            url = target.scrapeUrl,
            labels = target.labels,
            health =
                when (target.health) {
                    "up" -> Health.UP
                    "down" -> Health.DOWN
                    else -> Health.UNKNOWN
                },
            lastError = target.lastError.ifEmpty { null },
            lastScrape = target.lastScrape.unlessNever(),
            scrapeDuration = target.lastScrapeDuration.seconds,
            interval = target.scrapeInterval,
        )

    @Serializable
    private data class WireTargets(
        val activeTargets: List<WireTarget>,
    )

    @Serializable
    private data class WireTarget(
        val scrapePool: String,
        val scrapeUrl: String,
        val labels: Map<String, String> = emptyMap(),
        val health: String,
        val lastError: String = "",
        @Serializable(PrometheusTime::class)
        val lastScrape: Instant = NEVER,
        val lastScrapeDuration: Double = 0.0,
        val scrapeInterval: String = "",
    )
}
