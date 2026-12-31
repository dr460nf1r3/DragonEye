package org.dr460nf1r3.dragoneye.core.alerts

import org.dr460nf1r3.dragoneye.core.model.Profile

/** One silence of an action that makes several of them, also in more than one profile. */
public data class SilenceOrder(
    val profile: Profile,
    val draft: SilenceDraft,
)
