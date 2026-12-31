package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.LokiOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.SERVER_EXPRESSION_SOURCE
import org.dr460nf1r3.dragoneye.core.dashboard.model.SHARED_PANEL_SOURCE
import org.dr460nf1r3.dragoneye.core.dashboard.model.SharedPanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target

/**
 * The queries that a panel sends. A hidden query is only sent when an expression can need its result.
 * Ported from src/queryUtils.ts and src/datasource.ts of the Loki plugin 13.2.5 of Grafana (AGPL-3.0-only), for the
 * options of a Loki query.
 */
internal class TargetParser(
    private val names: DataSourceNames,
) {
    fun parse(panel: JsonObject): List<Target> {
        val queries = panel.groups("targets")
        val hasExpression = queries.any { isServerExpression(it[DATA_SOURCE]) }
        val source = names.uidOf(panel[DATA_SOURCE]).takeUnless { it == MIXED }
        val panelType = panel.group(DATA_SOURCE).text(TYPE).takeIf { source != null }
        val isForLines = panel.text(TYPE).let { it == LOGS || it == LOGS_TABLE }
        val refIds = UniqueNames(unnamed = "query")
        return queries
            .asSequence()
            .filter { hasExpression || it.flag("hide") != true }
            .map { targetOf(it, refId = refIds.next(it.filledText("refId")), panelSource = source) }
            .map { it to typeOf(it, panelType) }
            .filterNot { (target, type) -> target.isEmptyPrometheusQuery(type) }
            .map { (target, type) -> target.withSource(type, isForLines) }
            .toList()
    }

    private fun Target.withSource(
        type: String?,
        isForLines: Boolean,
    ): Target = copy(sourceType = type).run { if (type == LOKI) forLoki(isForLines) else this }

    private fun typeOf(
        target: Target,
        panelType: String?,
    ): String? = names.typeOf(target.sourceUid) ?: panelType ?: target.model.group(DATA_SOURCE).text(TYPE)

    // Prometheus gives an error for an empty query, so Grafana does not send one.
    private fun Target.isEmptyPrometheusQuery(sourceType: String?): Boolean =
        !isServerExpression && expression.isBlank() && ("expr" in model || sourceType == "prometheus")

    // Loki refuses an instant query for lines. Grafana has no formats for Loki, but a query keeps the one from before a
    // change of its data source.
    private fun Target.forLoki(isForLines: Boolean): Target {
        val type = model.text("queryType").takeIf { it in LOKI_QUERY_TYPES }
        val isInstantType = if (type == null) isInstant else type == INSTANT
        val isInstant = isInstantType && !isForLines
        return copy(
            isInstant = isInstant,
            isRange = !isInstant,
            format = "time_series",
            minStep = model.filledText("step"),
            loki = LokiOptions(maxLines = model.whole("maxLines") ?: names.maxLinesOf(sourceUid) ?: DEFAULT_MAX_LINES),
        )
    }

    private fun targetOf(
        query: JsonObject,
        refId: String,
        panelSource: String?,
    ): Target {
        val isInstant = query.flag("instant") == true
        val isExpression = isServerExpression(query[DATA_SOURCE])
        val source =
            if (isExpression) {
                SERVER_EXPRESSION_SOURCE
            } else {
                panelSource ?: names.uidOf(query[DATA_SOURCE]) ?: names.default
            }
        return Target(
            refId = refId,
            sourceUid = source,
            expression = query.text(if (isExpression) "expression" else "expr").orEmpty(),
            legend = query.filledText("legendFormat"),
            isInstant = isInstant,
            isRange = query.flag("range") == true || !isInstant,
            format = query.filledText("format") ?: "time_series",
            minStep = query.filledText("interval"),
            model = query,
            resampleWindow = if (isExpression) query.filledText("window") else null,
            shared = query.sharedPanel().takeIf { source == SHARED_PANEL_SOURCE },
        )
    }

    private fun JsonObject.sharedPanel() =
        SharedPanel(id = text("panelId").orEmpty(), hasTransformations = flag("withTransforms") == true)

    private companion object {
        const val DATA_SOURCE = "datasource"
        const val TYPE = "type"
        const val LOKI = "loki"
        const val INSTANT = "instant"
        const val DEFAULT_MAX_LINES = 1_000
        val LOKI_QUERY_TYPES = setOf(INSTANT, "range", "stream")

        /** The value of a panel in which each query has its own data source. */
        const val MIXED = "-- Mixed --"
    }
}
