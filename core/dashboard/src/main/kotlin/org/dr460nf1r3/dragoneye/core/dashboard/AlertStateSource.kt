package org.dr460nf1r3.dragoneye.core.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertStateRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertStates
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** Reads when the alerts of Prometheus were pending or firing. */
public interface AlertStateSource {
    /** Finds the rules that belong to each chart. A chart without a rule has no entry in the result. */
    public suspend fun read(
        profile: Profile,
        request: AlertStateRequest,
    ): Outcome<AlertStates>
}
