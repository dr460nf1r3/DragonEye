package org.dr460nf1r3.dragoneye.wear.app.alerts

import org.dr460nf1r3.dragoneye.core.wear.PhoneData
import org.dr460nf1r3.dragoneye.wear.app.action.PhoneEnd

/** The request for new data that the user waits for, or how the last one failed. */
internal sealed interface Refresh {
    data object Running : Refresh

    data class Failed(
        val end: PhoneEnd,
        /** What the watch had then. Other data makes the reason wrong. */
        val data: PhoneData,
    ) : Refresh
}
