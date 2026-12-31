package org.dr460nf1r3.dragoneye.feature.history.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.feature.history.filter.HistoryPeriod
import org.dr460nf1r3.dragoneye.feature.history.filter.LastPeriod

/**
 * The history of all alerts, or of one alert if there is a [fingerprint], which is the value of a `Fingerprint`. The
 * [matchers] and the [period] are the first filter.
 */
@Serializable
data class HistoryKey(
    val fingerprint: String? = null,
    val matchers: List<LabelMatcher> = emptyList(),
    val period: HistoryPeriod = HistoryPeriod.Last(LastPeriod.WEEK),
) : NavKey
