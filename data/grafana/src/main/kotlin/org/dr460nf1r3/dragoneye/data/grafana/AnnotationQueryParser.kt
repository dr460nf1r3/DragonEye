package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery.PanelChoice
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery.Source
import org.dr460nf1r3.dragoneye.core.dashboard.model.MOST_EVENTS

private const val PROMETHEUS_TYPE = "prometheus"
private const val TARGET = "target"
private const val DEFAULT_LIMIT = 100
internal const val DEFAULT_COLOR = "rgba(0, 211, 255, 1)"

/**
 * Reads the annotation queries of a dashboard. An old dashboard has the options of a query outside of its target.
 *
 * Ported from Grafana 13.4.0 (AGPL-3.0-only), `addBuiltInAnnotationQuery` in
 * `public/app/features/dashboard/state/DashboardModel.ts` and `prepareAnnotation` in
 * `public/app/plugins/datasource/grafana/datasource.ts`, and from `packages/grafana-prometheus/src/annotations.ts` of
 * its plugin for Prometheus 13.2.5 (AGPL-3.0-only).
 */
internal class AnnotationQueryParser(
    private val names: DataSourceNames,
) {
    fun parse(dashboard: JsonObject): List<AnnotationQuery> {
        val queries = dashboard.group("annotations").groups("list").map(::queryOf)
        return if (queries.any { it.isBuiltIn }) queries else listOf(BUILT_IN) + queries
    }

    private fun queryOf(query: JsonObject): AnnotationQuery {
        val filter = query.group("filter")
        return AnnotationQuery(
            name = query.text("name").orEmpty(),
            color = query.filledText("iconColor") ?: DEFAULT_COLOR,
            isOn = query.flag("enable") == true,
            isHidden = query.flag("hide") == true,
            isBuiltIn = query.whole("builtIn") == 1,
            source = sourceOf(query),
            panels =
                PanelChoice(ids = filter.texts("ids").mapNotNull { it.toLongOrNull() }, filter.flag("exclude") == true)
                    .takeIf { filter.isNotEmpty() },
        )
    }

    private fun sourceOf(query: JsonObject): Source {
        val reference = query["datasource"]
        val uid = names.uidOf(reference) ?: names.default
        val type = names.typeOf(uid) ?: query.group("datasource").text("type")
        return when {
            reference.isGrafana -> ownSource(query)
            type == PROMETHEUS_TYPE -> prometheusSource(query, uid)
            else -> Source.Unsupported
        }
    }

    private fun ownSource(query: JsonObject): Source {
        val target = if (TARGET in query) query.group(TARGET) else query
        val limit = target.whole("limit")?.takeIf { it > 0 }?.coerceAtMost(MOST_EVENTS) ?: DEFAULT_LIMIT
        val type = target.text("type") ?: "dashboard".takeUnless { TARGET in query }
        return when {
            target.text("queryType") == "timeRegions" -> Source.Unsupported
            type == "dashboard" -> Source.ThisDashboard(limit)
            else -> Source.Tagged(target.texts("tags"), isAnyEnough = target.flag("matchAny") == true, limit = limit)
        }
    }

    private fun prometheusSource(
        query: JsonObject,
        uid: String,
    ): Source {
        val target = query.group(TARGET)
        return Source.Prometheus(
            sourceUid = uid,
            expression = target.filledText("expr") ?: query.text("expr").orEmpty(),
            step = target.filledText("interval") ?: query.filledText("step"),
            titleFormat = query.filledText("titleFormat"),
            textFormat = query.filledText("textFormat"),
            tagLabels =
                query.filledText("tagKeys")?.run { split(',').map { it.trim() } }.orEmpty(),
            isValueTime = query.flag("useValueForTime") == true,
        )
    }

    private companion object {
        val BUILT_IN =
            AnnotationQuery(
                name = "Annotations & Alerts",
                color = DEFAULT_COLOR,
                isOn = true,
                isHidden = true,
                isBuiltIn = true,
                source = Source.ThisDashboard(DEFAULT_LIMIT),
            )
    }
}
