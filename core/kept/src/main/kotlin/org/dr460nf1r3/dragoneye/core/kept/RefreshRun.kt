package org.dr460nf1r3.dragoneye.core.kept

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import java.time.Instant

/** The end of one refresh in the background. It has no text of a server. */
@Serializable
public data class RefreshRun(
    @Serializable(InstantSerializer::class) val endedAt: Instant,
    val end: End,
    /** The dashboards that the run saved before its end. */
    val dashboards: Int,
) {
    public enum class End {
        COMPLETE,
        TIME_LIMIT,
        SIGNED_OUT,
        UNREACHABLE,
        FAILED,
    }
}
