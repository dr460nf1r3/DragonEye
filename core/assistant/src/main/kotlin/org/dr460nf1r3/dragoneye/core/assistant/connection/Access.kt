package org.dr460nf1r3.dragoneye.core.assistant.connection

import kotlinx.serialization.Serializable

@Serializable
public enum class Access {
    READ_ONLY,

    /** The model can suggest a change. Only the user can carry it out. */
    SUGGEST_CHANGES,
}
