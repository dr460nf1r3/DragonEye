package org.dr460nf1r3.dragoneye.core.assistant.read

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.AlertmanagerStatus
import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.assistant.note
import org.dr460nf1r3.dragoneye.core.assistant.tool.PreparedCall
import org.dr460nf1r3.dragoneye.core.assistant.tool.ResultSize
import org.dr460nf1r3.dragoneye.core.assistant.tool.StepTarget
import org.dr460nf1r3.dragoneye.core.assistant.tool.Tool
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolAnswer
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.assistant.tool.forModel
import org.dr460nf1r3.dragoneye.core.assistant.tool.shortLine
import org.dr460nf1r3.dragoneye.core.health.AlertmanagerMetrics
import org.dr460nf1r3.dragoneye.core.health.ConfigurationReload
import org.dr460nf1r3.dragoneye.core.health.PrometheusHealth
import org.dr460nf1r3.dragoneye.core.health.Reading
import org.dr460nf1r3.dragoneye.core.health.StackHealth
import org.dr460nf1r3.dragoneye.core.health.StackHealthSource
import org.dr460nf1r3.dragoneye.core.health.problems
import org.dr460nf1r3.dragoneye.core.model.Profile

internal class ReadStackHealth(
    private val source: StackHealthSource,
    private val moments: Moments,
) : Tool<ReadStackHealth.Input>(
        ToolName.STACK_HEALTH,
        Input.serializer(),
        "Reads the state of Prometheus, Alertmanager, Grafana and the relay themselves: version, configuration, " +
            "storage, targets that are down, rules that fail, and notifications that fail.",
    ) {
    override suspend fun prepare(
        profile: Profile,
        input: Input,
    ): PreparedCall =
        PreparedCall(target = StepTarget.Health) {
            val health = source.read(profile)
            ToolAnswer.Read(textOf(health), ResultSize(SERVICES, ResultSize.Unit.SERVICES))
        }

    private fun textOf(health: StackHealth): String {
        val lines =
            listOf(
                moments.note(),
                "Problems: ${health.problems().joinToString().ifEmpty { "none" }}",
                "Grafana: ${health.grafana.text {
                    "version ${it.version ?: "hidden"}, database works: ${it.isDatabaseWorking}"
                }}",
                "Relay: " +
                    health.relay.text {
                        "version ${it.version}, last webhook ${it.lastWebhookAt?.let(moments::text) ?: "never"}"
                    },
            )
        return (lines + prometheus(health.prometheus) + alertmanager(health.alertmanager)).joinToString("\n")
    }

    private fun prometheus(health: PrometheusHealth): List<String> =
        listOf(
            "Prometheus: ${health.version.text { "version $it" }}",
            "Prometheus runtime: " +
                health.runtime.text { runtime ->
                    "started ${moments.text(runtime.startedAt)}, ${reload(runtime.configuration)}, " +
                        "retention ${runtime.retention}, damages of the storage ${runtime.corruptions}"
                },
            "Prometheus storage: ${health.storage.text { "${it.series} series, ${it.bytes} bytes" }}",
            "Targets that are down: ${health.targets.text { "${it.failed} of ${it.total}" }}",
            "Rules that fail: ${health.rules.text { "${it.failed} of ${it.total}" }}",
        )

    private fun alertmanager(health: StackHealth.AlertmanagerHealth): List<String> =
        listOf(
            "Alertmanager: ${health.status.text(::statusOf)}",
            "Alertmanager configuration: ${health.metrics.configuration.text(::reload)}",
            "Notifications that failed in ${AlertmanagerMetrics.FAILURE_HOURS} hours: " +
                health.metrics.failures.text { all ->
                    all.joinToString { "${shortLine(it.integration)} ${it.count}" }.ifEmpty { "none" }
                },
        )

    private fun statusOf(status: AlertmanagerStatus) =
        "version ${status.version}, started ${moments.text(status.startedAt)}, cluster ${status.cluster.state} with " +
            "${status.cluster.peers.size} peers"

    private fun reload(reload: ConfigurationReload): String {
        val end = if (reload.isSuccessful) "is loaded" else "is NOT valid, so the service runs with an older one"
        return "the configuration $end, last success ${moments.text(reload.loadedAt)}"
    }

    @Serializable
    class Input

    private companion object {
        const val SERVICES = 4
    }
}

private fun <T> Reading<T>.text(known: (T) -> String): String =
    when (this) {
        is Reading.Known -> known(value)
        is Reading.NotPermitted -> "The user has no permission to read it."
        Reading.NotConfigured -> "The profile does not have it."
        Reading.NotAvailable -> "The service does not give this value."
        is Reading.Failed -> "FAILED. ${error.forModel()}"
    }
