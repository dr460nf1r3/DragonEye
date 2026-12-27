package org.dr460nf1r3.dragoneye.core.model

import kotlinx.serialization.Serializable
import java.time.Duration

/** What the user can choose about the silences of a profile. */
@Serializable
public data class SilenceRules(
    val acknowledgementMinutes: Int = 30,
    /** A silence of more alerts needs a second confirmation. */
    val confirmationLimit: Int = 10,
) {
    val acknowledgement: Duration get() = Duration.ofMinutes(acknowledgementMinutes.toLong())

    public companion object {
        /** An acknowledgement is short, because an alert that nobody corrected must come back. */
        public val ACKNOWLEDGEMENT_MINUTES: IntRange = 1..1440

        public val CONFIRMATION_LIMITS: IntRange = 0..1000
    }
}
