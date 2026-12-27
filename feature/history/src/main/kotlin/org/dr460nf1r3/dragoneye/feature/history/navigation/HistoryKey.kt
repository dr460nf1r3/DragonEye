package org.dr460nf1r3.dragoneye.feature.history.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** The history of all alerts, or of one alert if there is a [fingerprint], which is the value of a `Fingerprint`. */
@Serializable
data class HistoryKey(
    val fingerprint: String? = null,
) : NavKey
