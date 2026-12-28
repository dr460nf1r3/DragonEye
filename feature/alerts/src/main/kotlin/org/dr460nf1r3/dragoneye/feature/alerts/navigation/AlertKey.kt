package org.dr460nf1r3.dragoneye.feature.alerts.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** The [fingerprint] is the value of a `Fingerprint`. */
@Serializable
data class AlertKey(
    val fingerprint: String,
) : NavKey
