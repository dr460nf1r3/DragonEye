package org.dr460nf1r3.dragoneye.data.prometheus

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.health.ConfigurationReload
import org.dr460nf1r3.dragoneye.core.health.PrometheusHealth.Runtime
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.then
import java.time.Instant

/** Reads the answers of the status API, and those of a query for the metrics of a service. */
internal object PrometheusStatusParser {
    fun version(answer: ApiResponse): Outcome<String> =
        PrometheusAnswerParser.data(answer, WireBuild.serializer()).then { Outcome.Success(it.version) }

    fun runtime(answer: ApiResponse): Outcome<Runtime> =
        PrometheusAnswerParser.data(answer, WireRuntime.serializer()).then { Outcome.Success(it.toRuntime()) }

    fun samples(answer: ApiResponse): Outcome<List<WireVector.Sample>> =
        PrometheusAnswerParser.data(answer, WireVector.serializer()).then { Outcome.Success(it.result) }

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
}
