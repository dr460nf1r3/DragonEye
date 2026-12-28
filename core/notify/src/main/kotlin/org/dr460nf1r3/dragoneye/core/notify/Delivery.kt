package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.serialization.Serializable

/** How the phone tells about an alert, from the least to the most. */
@Serializable
public enum class Delivery {
    /** The alert waits, so the next refresh with another rule shows it, for example after the quiet hours. */
    NONE,
    SILENT,
    SOUND,
}
