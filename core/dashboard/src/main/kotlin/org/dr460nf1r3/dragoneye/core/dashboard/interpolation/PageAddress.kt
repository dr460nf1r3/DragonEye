package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardZone
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryPeriod
import org.dr460nf1r3.dragoneye.core.model.Profile

private const val INCLUDED = "include"
private const val EXCLUDED = "exclude"
private const val PERCENT = "percentencode"

/** The address of the open dashboard in Grafana. The [path] starts with the one of the server. */
internal class PageAddress(
    private val path: String,
    window: TimeWindow,
    zone: DashboardZone,
) {
    val timeQuery: String = "from=${encode(window.from)}&to=${encode(window.to)}&timezone=${encode(zone.inAddress())}"

    /**
     * Null if the [reference] does not name a part of the address. The [variableQuery] has all values. If it is longer
     * than the [room], it is not complete, so no format can make it shorter.
     */
    fun textOf(
        reference: Reference,
        variableQuery: String,
        room: Int,
    ): String? =
        when (reference.name) {
            "__url_time_range" -> timeQuery
            "__all_variables" -> variableQuery
            "__url" -> variableQuery.takeIf { it.length > room } ?: pageText(reference, variableQuery)
            else -> null
        }

    private fun pageText(
        reference: Reference,
        variableQuery: String,
    ): String {
        val queries = listOf(timeQuery, variableQuery).filter { it.isNotEmpty() }
        return when (reference.path?.text) {
            "params" -> {
                selectedParameters(queries, reference.format)
            }

            "path" -> {
                path
            }

            else -> {
                (path + selectedParameters(queries, null)).let {
                    if (reference.format == PERCENT) encode(it) else it
                }
            }
        }
    }

    companion object {
        val NAMES: Set<String> = setOf("__url", "__url_time_range", "__all_variables")
    }
}

/** The names and the values that each text of a dashboard can have. Null if the [window] is not valid. */
internal fun globalsOf(
    profile: Profile,
    resolved: ResolvedDashboard,
    window: TimeWindow,
    period: QueryPeriod,
): Globals? =
    period.rangeOf(window)?.let { range ->
        val dashboard = resolved.dashboard
        val serverPath =
            profile.grafanaUrl
                .substringAfter("://")
                .trimEnd('/')
                .dropWhile { it != '/' }
        Globals
            .forDashboard(dashboard, range, period.zone)
            .withAccount(resolved.account)
            .withPage(PageAddress("$serverPath/d/${dashboard.uid}", window, dashboard.timeZone))
    }

/**
 * The parameters that the [format] names, for example `exclude:from,to`.
 *
 * Ported from `packages/scenes/src/variables/macros/urlMacros.ts` of Grafana Scenes 9.3.0 (Apache-2.0).
 */
internal fun selectedParameters(
    queries: List<String>,
    format: String?,
): String {
    val names = format?.substringAfter(':', "").orEmpty().split(',')
    val parameters =
        queries.flatMap { it.split('&') }.filter { parameter ->
            val isNamed = decode(parameter.substringBefore('=')) in names
            when (format?.substringBefore(':')) {
                INCLUDED -> isNamed
                EXCLUDED -> !isNamed
                else -> true
            }
        }
    return parameters.joinToString("&", prefix = "?")
}

private fun DashboardZone.inAddress(): String =
    when (this) {
        DashboardZone.Device -> "browser"
        is DashboardZone.Fixed -> zoneId
    }
