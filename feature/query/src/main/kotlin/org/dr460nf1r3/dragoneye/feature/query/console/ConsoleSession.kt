package org.dr460nf1r3.dragoneye.feature.query.console

import org.dr460nf1r3.dragoneye.core.model.Profile

/** Null instead of a session means that the profile is still unknown. */
internal data class ConsoleSession(
    val profile: Profile?,
)
