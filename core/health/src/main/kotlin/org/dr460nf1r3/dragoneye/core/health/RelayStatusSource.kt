package org.dr460nf1r3.dragoneye.core.health

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** What the relay of a profile tells about itself. */
public interface RelayStatusSource {
    /** A relay that is older than the status gives `NotFound`. */
    public suspend fun status(profile: Profile): Outcome<RelayStatus>
}
