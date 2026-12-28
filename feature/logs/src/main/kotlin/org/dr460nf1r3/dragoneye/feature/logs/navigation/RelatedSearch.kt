package org.dr460nf1r3.dragoneye.feature.logs.navigation

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow

/** The labels of an alert or of a PromQL query. The log screen makes a query from those that Loki has too. */
@Serializable
data class RelatedSearch(
    val matchers: List<LabelMatcher>,
    override val window: TimeWindow,
) : LogLink
