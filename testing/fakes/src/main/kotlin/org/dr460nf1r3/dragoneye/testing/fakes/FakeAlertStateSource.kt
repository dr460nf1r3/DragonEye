package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.dashboard.AlertStateSource
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertStateRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertStates
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** No rule belongs to a chart until the test sets the [states]. */
class FakeAlertStateSource(
    var states: Outcome<AlertStates> = Outcome.Success(AlertStates(byPanel = emptyMap(), isIncomplete = false)),
) : AlertStateSource {
    val requests = mutableListOf<AlertStateRequest>()

    override suspend fun read(
        profile: Profile,
        request: AlertStateRequest,
    ): Outcome<AlertStates> {
        requests += request
        return states
    }
}
