package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target

/** A link without a title has its address. */
internal val ResolvedLink.shownTitle: String
    get() =
        title.ifBlank {
            when (val target = target) {
                is Target.Browser -> target.url
                is Target.OneDashboard -> target.uid
                is Target.Dashboards -> target.tags.joinToString()
                is Target.Refused -> target.address
            }
        }
