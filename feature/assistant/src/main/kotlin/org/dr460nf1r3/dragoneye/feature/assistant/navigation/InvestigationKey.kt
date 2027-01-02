package org.dr460nf1r3.dragoneye.feature.assistant.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** The investigation of one alert group of the active profile. The [group] is the value of a `NotificationKey`. */
@Serializable
data class InvestigationKey(
    val group: String,
) : NavKey
