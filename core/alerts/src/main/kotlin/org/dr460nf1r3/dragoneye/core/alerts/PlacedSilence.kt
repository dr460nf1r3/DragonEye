package org.dr460nf1r3.dragoneye.core.alerts

import org.dr460nf1r3.dragoneye.core.model.Profile

/** A silence that the server of the [profile] has. */
public data class PlacedSilence(
    val profile: Profile,
    val id: SilenceId,
)
