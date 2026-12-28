package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.SERVER_EXPRESSION_SOURCE
import org.dr460nf1r3.dragoneye.core.dashboard.model.SHARED_PANEL_SOURCE
import org.dr460nf1r3.dragoneye.core.dashboard.model.SharedPanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target

/** The queries that a panel sends. A hidden query is only sent when an expression can need its result. */
internal class TargetParser(
    private val names: DataSourceNames,
) {
    fun parse(panel: JsonObject): List<Target> {
        val queries = panel.groups("targets")
        val hasExpression = queries.any { isServerExpression(it[DATA_SOURCE]) }
        val source = names.uidOf(panel[DATA_SOURCE]).takeUnless { it == MIXED }
        val refIds = UniqueNames(unnamed = "query")
        return queries
            .asSequence()
            .filter { hasExpression || it.flag("hide") != true }
            .map { targetOf(it, refId = refIds.next(it.filledText("refId")), panelSource = source) }
            .filterNot { it.isEmptyPrometheusQuery() }
            .toList()
    }

    // Prometheus gives an error for an empty query, so Grafana does not send one.
    private fun Target.isEmptyPrometheusQuery(): Boolean {
        val sourceType = names.typeOf(sourceUid) ?: model.group(DATA_SOURCE).text("type")
        return !isServerExpression && expression.isBlank() && ("expr" in model || sourceType == "prometheus")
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

        /** The value of a panel in which each query has its own data source. */
        const val MIXED = "-- Mixed --"
    }
}
