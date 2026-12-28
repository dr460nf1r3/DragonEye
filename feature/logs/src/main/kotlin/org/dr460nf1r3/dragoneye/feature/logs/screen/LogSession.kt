package org.dr460nf1r3.dragoneye.feature.logs.screen

import org.dr460nf1r3.dragoneye.core.model.Profile

/** The active profile with the UID of the data source for its lines. */
internal data class LogSession(
    val profile: Profile?,
    val source: String?,
)
