package org.dr460nf1r3.dragoneye.core.dashboard.links

import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Interpolation
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.address
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.isInLinks
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.plain
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardLink.Target.Address
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardLink.Target.Tagged
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection

private const val TIME_QUERY = "\${__url_time_range}"
private const val VARIABLE_QUERY = "\${__all_variables}"

/** Puts the values of the open dashboard into its links. */
internal class LinkResolution(
    private val addresses: LinkAddresses,
    private val variables: List<ResolvedVariable>,
    private val values: Interpolation,
    private val window: TimeWindow,
) {
    fun resolve(link: DashboardLink): ResolvedLink {
        val title = values.plain(link.title)
        return when (val target = link.target) {
            is Address -> {
                val url = values.address(target.url)
                ResolvedLink(title.ifBlank { url }, addresses.targetOf(withQueries(url, link)))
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
        val queries =
            listOf(TIME_QUERY.takeIf { link.hasTime }, VARIABLE_QUERY.takeIf { link.hasVariables })
                .mapNotNull { it?.let(values::plain) }
        return queries.filter { it.isNotEmpty() }.fold(url) { address, query ->
            val sign = if ('?' in address) "&" else "?"
            address + sign + query
        }
    }

    private fun startOf(link: DashboardLink): DashboardStart {
        val values = if (link.hasVariables) variables.inLinks() else emptyMap()
        return DashboardStart(
            window = window.takeIf { link.hasTime },
            selection = VariableSelection(values, fromLink = values.keys),
        )
    }
}

// A constant belongs to its dashboard.
private fun List<ResolvedVariable>.inLinks() = filter { it.isInLinks }.associate { it.variable.name to it.value }
