package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.serialization.Serializable

/** When the phone tells that a silence ends soon. */
@Serializable
public data class SilenceRule(
    val isOn: Boolean = true,
    /** How long before the end. */
    val leadMinutes: Int = 15,
    /** False for only the silences whose creator is the user of the profile. */
    val isForAll: Boolean = false,
) {
    public companion object {
        /** The minutes that the user can choose for [leadMinutes]. */
        public val LEADS: List<Int> = listOf(5, 15, 30, 60)
    }
}
