package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.serialization.Serializable

/** What the assistant thinks of a new alert. It changes nothing in the stack. */
@Serializable
public data class Verdict(
    val advice: Advice,
    /** One sentence of the model as plain text. Null if it gave none, and the app then has a text of its own. */
    val reason: String? = null,
) {
    @Serializable
    public enum class Advice {
        /** Something is broken or gets worse, and it does not end by itself. */
        STEP_IN,

        /** The cause is known or harmless, or the problem is over. */
        CAN_BE_SILENCED,

        /** The data is missing or does not agree. */
        NOT_CLEAR,
    }

    public companion object {
        /** A longer reason has no space in a notification. */
        public const val REASON_CHARACTERS: Int = 160
    }
}
