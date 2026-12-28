package org.dr460nf1r3.dragoneye.core.dashboard.links

import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Interpolation
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.TextBudget
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.address
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.label
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.LinkBase

/**
 * Puts the values of the dashboard into the links of the values. The names that only a value has stay in them. All
 * links share one budget, so many of them cannot take the room of the titles.
 */
internal class FieldLinks(
    private val base: LinkBase,
) {
    private val budget = TextBudget()

    fun resolved(
        link: DataLink,
        values: Interpolation,
    ): DataLink {
        val own = values.within(budget)
        return DataLink(title = own.label(link.title), url = own.address(link.url), base = base)
    }
}
