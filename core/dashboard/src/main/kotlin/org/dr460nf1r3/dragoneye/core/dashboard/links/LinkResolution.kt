package org.dr460nf1r3.dragoneye.core.dashboard.links

import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Globals
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Interpolation
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.ValueFormat
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.reference
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardLink.Target.Address
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardLink.Target.Tagged
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection

/** Puts the values of the open dashboard into its links. A link that leads nowhere is left out. */
internal class LinkResolution(
    private val addresses: LinkAddresses,
    variables: List<ResolvedVariable>,
    globals: Globals,
    private val window: TimeWindow,
) {
    // A constant belongs to its dashboard, so Grafana never puts it into an address.
    private val given = variables.filterNot { it.variable is Variable.Constant }
    private val timeQuery = "from=${window.from}&to=${window.to}"
    private val variableQuery = given.joinToString("&") { ValueFormat.QUERYPARAM.format(it.reference(it.value)) }
    private val interpolation =
        Interpolation(
            variables,
            globals.with(mapOf("__url_time_range" to timeQuery, "__all_variables" to variableQuery)),
        )

    fun resolve(link: DashboardLink): ResolvedLink? {
        val title = interpolation.plain(link.title)
        return when (val target = link.target) {
            is Address -> {
                val url = interpolation.plain(target.url)
                addresses.targetOf(withQueries(url, link))?.let { ResolvedLink(title.ifBlank { url }, it) }
            }

            is Tagged -> {
                ResolvedLink(
                    title = title.ifBlank { target.tags.joinToString(", ") },
                    target = ResolvedLink.Target.Dashboards(target.tags, startOf(link)),
                )
            }
        }
    }

    private fun withQueries(
        url: String,
        link: DashboardLink,
    ): String {
        val queries = listOf(timeQuery.takeIf { link.hasTime }, variableQuery.takeIf { link.hasVariables })
        return queries.filterNot { it.isNullOrEmpty() }.fold(url) { address, query ->
            val sign = if ('?' in address) "&" else "?"
            address + sign + query
        }
    }

    private fun startOf(link: DashboardLink) =
        DashboardStart(
            window = window.takeIf { link.hasTime },
            selection =
                VariableSelection(
                    if (link.hasVariables) given.associate { it.variable.name to it.value } else emptyMap(),
                ),
        )
}
