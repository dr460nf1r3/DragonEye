package org.dr460nf1r3.dragoneye.core.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelRequest
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

public interface PanelQueries {
    /** A query that fails is an error in [PanelData], and the call fails only if no query has an answer. */
    public suspend fun run(
        profile: Profile,
        request: PanelRequest,
    ): Outcome<PanelData>
}
