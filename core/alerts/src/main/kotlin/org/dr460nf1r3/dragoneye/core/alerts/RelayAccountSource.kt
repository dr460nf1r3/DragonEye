package org.dr460nf1r3.dragoneye.core.alerts

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** The user of a profile at its relay. */
public interface RelayAccountSource {
    /** A relay that is older than the users gives `NotFound`, as does a profile without a relay. */
    public suspend fun account(profile: Profile): Outcome<RelayAccount>
}
