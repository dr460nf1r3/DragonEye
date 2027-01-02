package org.dr460nf1r3.dragoneye.core.notify

import java.time.Duration

public sealed interface InvestigationEnd {
    /** There is a verdict or a failure, or nobody needs one any more. */
    public data object Done : InvestigationEnd

    /** A fault that can go away. */
    public data class Again(
        /** What the server asked for. Null if the caller decides. */
        val after: Duration? = null,
    ) : InvestigationEnd
}
