package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.dashboard.PanelTransformer
import org.dr460nf1r3.dragoneye.core.dashboard.PanelTransformer.Zones
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.Transformation
import org.dr460nf1r3.dragoneye.core.model.Outcome

/** Leaves the data as it is until the test sets an [answer]. */
class FakePanelTransformer(
    var answer: (PanelData) -> Outcome<PanelData> = { Outcome.Success(it) },
) : PanelTransformer {
    val calls = mutableListOf<Pair<List<Transformation>, Zones>>()

    override fun transform(
        data: PanelData,
        transformations: List<Transformation>,
        zones: Zones,
    ): Outcome<PanelData> {
        calls += transformations to zones
        return answer(data)
    }
}
