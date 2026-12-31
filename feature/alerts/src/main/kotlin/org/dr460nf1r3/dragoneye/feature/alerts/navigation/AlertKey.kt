package org.dr460nf1r3.dragoneye.feature.alerts.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * The [fingerprint] is the value of a `Fingerprint`, and the [profile] the one of a `ProfileId`. Two profiles can have
 * an alert with the same labels and thus with the same fingerprint. The screen always reads the active profile, which
 * the app changes first. A link has no profile here, and neither has the state that an older version saved.
 */
@Serializable
data class AlertKey(
    val fingerprint: String,
    val profile: String? = null,
) : NavKey
