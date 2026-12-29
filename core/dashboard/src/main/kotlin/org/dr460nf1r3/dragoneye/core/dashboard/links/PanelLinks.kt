package org.dr460nf1r3.dragoneye.core.dashboard.links

import org.dr460nf1r3.dragoneye.core.dashboard.execution.panel
import org.dr460nf1r3.dragoneye.core.dashboard.execution.valuesFor
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Globals
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Interpolation
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.address
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.label
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataPoint
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelLinks
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryPeriod
import org.dr460nf1r3.dragoneye.core.dashboard.variables.sourceOf

/** Null without such a panel or a valid [period]. The view can have another period than the dashboard. */
internal fun DashboardView.linksOf(
    key: PanelKey,
    period: QueryPeriod,
): PanelLinks? {
    val panel = resolved.panel(key)
    val values = panel?.let { valuesFor(it, period) } ?: return null
    val addresses = LinkAddresses(grafanaUrl = profile.grafanaUrl, uid = resolved.dashboard.uid)
    val links = FieldLinks(addresses.base)
    val written = resolved.dashboard.sourceOf(panel)?.fields
    return PanelLinks(
        own = panel.links.map { it.resolvedWith(values, addresses) },
        fields =
            written?.let { source -> panel.fields.withLinksOf(source) { links.resolved(it, values) } } ?: panel.fields,
    )
}

/**
 * The links of a value, after the dashboard gave its values to them. A link without a title has its address, and one
 * without both has nothing to show.
 */
public fun DataPoint.resolvedLinks(): List<ResolvedLink> {
    val values = Interpolation(variables = emptyList(), globals = Globals(emptyMap(), zone)).withPoint(names)
    return links.map { it.inOneLine().resolvedWith(values, it.addresses()) }.filter { it.title.isNotBlank() }
}

// The author can write an address over several lines.
private fun DataLink.inOneLine(): DataLink = copy(url = url.lines().joinToString(""))

private fun DataLink.addresses() = LinkAddresses(grafanaUrl = base?.grafanaUrl.orEmpty(), uid = base?.uid.orEmpty())

private fun DataLink.resolvedWith(
    values: Interpolation,
    addresses: LinkAddresses,
): ResolvedLink {
    val address = values.address(url)
    return ResolvedLink(title = values.label(title).ifBlank { address }, target = addresses.targetOf(address))
}

private fun FieldRules.withLinksOf(
    written: FieldRules,
    change: (DataLink) -> DataLink,
): FieldRules {
    fun FieldOptions.withLinks(source: FieldOptions) = copy(links = source.links?.map(change))
    return FieldRules(
        defaults = defaults.withLinks(written.defaults),
        overrides =
            overrides.zip(written.overrides) { own, source ->
                own.copy(options = own.options.withLinks(source.options))
            },
    )
}
