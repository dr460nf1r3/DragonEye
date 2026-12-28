package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.dashboard.PanelQueries
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelRequest
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** Has no frames until the test sets an [answer], which can suspend to hold a query open. */
class FakePanelQueries(
    var answer: suspend (PanelRequest) -> Outcome<PanelData> = {
        Outcome.Success(PanelData(frames = emptyList(), errors = emptyMap()))
    },
) : PanelQueries {
    val requests = mutableListOf<PanelRequest>()

    override suspend fun run(
        profile: Profile,
        request: PanelRequest,
    ): Outcome<PanelData> {
        requests += request
        return answer(request)
    }
}
