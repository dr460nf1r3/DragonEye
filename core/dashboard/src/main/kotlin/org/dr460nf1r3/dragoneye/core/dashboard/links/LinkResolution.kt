package org.dr460nf1r3.dragoneye.core.dashboard.links

import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Interpolation
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.address
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.plain
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardLink.Target.Address
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardLink.Target.Tagged
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow

private const val TIME_QUERY = "\${__url_time_range}"
private const val VARIABLE_QUERY = "\${__all_variables}"

/** Puts the values of the open dashboard into its links. */
internal class LinkResolution(
    private val addresses: LinkAddresses,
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
                val start =
                    startWith(
                        window = window.takeIf { link.hasTime },
                        variables = values.variables.takeIf { link.hasVariables },
                    )
                ResolvedLink(
                    title = title.ifBlank { target.tags.joinToString(", ") },
                    target = ResolvedLink.Target.Dashboards(target.tags, start),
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
}
