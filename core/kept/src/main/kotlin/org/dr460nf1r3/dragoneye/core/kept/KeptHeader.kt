package org.dr460nf1r3.dragoneye.core.kept

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import java.time.Instant

/** What a list shows of an entry without its content. */
@Serializable
public data class KeptHeader(
    val kind: String,
    val version: Int,
    /** Unique for the [kind], for example the UID of a dashboard or of a data source. */
    val id: String,
    /** The time when the server gave the content. */
    @Serializable(InstantSerializer::class)
    val readAt: Instant,
    val title: String = "",
    /** See [KeptKind.isEvictable]. The store does not know the kinds, so the entry says it. */
    val isEvictable: Boolean = false,
)
