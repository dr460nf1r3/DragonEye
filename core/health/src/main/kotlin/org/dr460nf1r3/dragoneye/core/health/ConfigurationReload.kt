package org.dr460nf1r3.dragoneye.core.health

import java.time.Instant

public data class ConfigurationReload(
    /** False if the service runs with an older configuration, because the new one is not valid. */
    val isSuccessful: Boolean,
    /** The last time that a reload succeeded. */
    val loadedAt: Instant,
)
