package org.dr460nf1r3.dragoneye.core.kept

import kotlinx.serialization.Serializable

/** The refresh in the background of one profile. */
@Serializable
public data class ProfileOffline(
    /** Null if nothing is refreshed in the background. */
    val interval: RefreshInterval? = null,
    val isUnmeteredOnly: Boolean = true,
    val isChargingOnly: Boolean = true,
    /** Without a starred dashboard there is nothing to refresh. */
    val hasStars: Boolean = false,
    val lastRun: RefreshRun? = null,
)
