package org.dr460nf1r3.dragoneye.core.assistant.connection

import kotlinx.serialization.Serializable

/** What the assistant can do for a profile. Each access contains the ones before it. */
@Serializable
public enum class Access {
    READ_ONLY,

    /** The model can suggest a change. Only the user can carry it out. */
    SUGGEST_CHANGES,

    /** The model can also send a query in the own language of a data source. Nobody confirms it, and it can write. */
    FREE_QUERIES,
    ;

    public val hasSuggestions: Boolean get() = contains(SUGGEST_CHANGES)

    public val hasFreeQueries: Boolean get() = contains(FREE_QUERIES)

    /** True if a tool that needs the [other] access can run. */
    public operator fun contains(other: Access): Boolean = this >= other
}
