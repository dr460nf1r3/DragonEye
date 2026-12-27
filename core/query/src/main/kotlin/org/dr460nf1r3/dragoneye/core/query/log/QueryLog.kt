package org.dr460nf1r3.dragoneye.core.query.log

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import java.time.Instant

/** The history and the saved queries of one profile. Each change gives a new log. */
@Serializable
public data class QueryLog(
    /** The newest query is the first one. An expression with the same mode is only in the list one time. */
    val past: List<Past> = emptyList(),
    /** In the order of the names. */
    val saved: List<Saved> = emptyList(),
) {
    @Serializable
    public data class Past(
        val expression: String,
        val mode: ConsoleQuery.Mode,
        @Serializable(InstantSerializer::class)
        val ranAt: Instant,
    )

    @Serializable
    public data class Saved(
        val name: String,
        val expression: String,
        val mode: ConsoleQuery.Mode,
    )
}
