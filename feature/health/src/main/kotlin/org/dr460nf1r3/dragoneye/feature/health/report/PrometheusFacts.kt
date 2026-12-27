package org.dr460nf1r3.dragoneye.feature.health.report

import androidx.annotation.StringRes
import org.dr460nf1r3.dragoneye.core.health.HealthProblem
import org.dr460nf1r3.dragoneye.core.health.PrometheusHealth
import org.dr460nf1r3.dragoneye.core.health.PrometheusHealth.Runtime
import org.dr460nf1r3.dragoneye.core.health.PrometheusHealth.Share
import org.dr460nf1r3.dragoneye.core.health.PrometheusHealth.Storage
import org.dr460nf1r3.dragoneye.feature.health.R

internal class PrometheusFacts(
    private val writer: FactWriter,
) {
    private val text = writer.text

    fun factsOf(prometheus: PrometheusHealth): List<HealthFact> =
        prometheus.version.facts { listOf(writer.write(R.string.health_version, it)) } +
            prometheus.runtime.facts { listOf(writer.uptime(it.startedAt)) } +
            prometheus.targets.facts { listOf(targets(it)) } +
            prometheus.rules.facts { listOf(rules(it)) } +
            prometheus.runtime.facts(::runtime) +
            prometheus.storage.facts(::storage)

    private fun targets(targets: Share): HealthFact =
        writer.write(
            label = R.string.health_targets,
            value = share(targets, some = R.string.health_targets_down, none = R.string.health_targets_up),
            problem = HealthProblem.TARGETS_DOWN,
        )

    private fun rules(rules: Share): HealthFact =
        writer.write(
            label = R.string.health_rules,
            value = share(rules, some = R.string.health_rules_fail, none = R.string.health_rules_work),
            problem = HealthProblem.RULES_FAIL,
        )

    private fun share(
        share: Share,
        @StringRes some: Int,
        @StringRes none: Int,
    ): String =
        when {
            share.total == 0 -> text.string(R.string.health_none)
            share.failed == 0 -> text.string(none, text.number(share.total))
            else -> text.string(some, text.number(share.failed), text.number(share.total))
        }

    private fun runtime(runtime: Runtime): List<HealthFact> =
        listOfNotNull(
            writer.configuration(runtime.configuration, HealthProblem.PROMETHEUS_CONFIGURATION),
            writer.write(R.string.health_retention, runtime.retention).takeIf { runtime.retention.isNotEmpty() },
            corruptions(runtime.corruptions).takeIf { runtime.corruptions > 0 },
        )

    private fun corruptions(count: Int): HealthFact =
        writer.write(
            label = R.string.health_corruptions,
            value = text.count(R.plurals.health_corruptions_count, count = count),
            problem = HealthProblem.STORAGE_DAMAGED,
        )

    private fun storage(storage: Storage): List<HealthFact> =
        listOf(
            writer.write(R.string.health_storage, text.size(storage.bytes)),
            writer.write(R.string.health_series, text.number(storage.series)),
        )
}
