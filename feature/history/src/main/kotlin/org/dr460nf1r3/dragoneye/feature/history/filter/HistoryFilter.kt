package org.dr460nf1r3.dragoneye.feature.history.filter

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher

@Serializable
internal data class HistoryFilter(
    val period: HistoryPeriod = HistoryPeriod.Last(LastPeriod.WEEK),
    /** An alert must match all of them. */
    val matchers: List<LabelMatcher> = emptyList(),
)
