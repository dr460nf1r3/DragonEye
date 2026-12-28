package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.dashboard.AnnotationSource
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** Has no annotations until the test sets an [answer], which can suspend to hold a query open. */
class FakeAnnotationSource(
    var answer: suspend (AnnotationRequest) -> Outcome<List<ChartEvent.Annotation>> = { Outcome.Success(emptyList()) },
) : AnnotationSource {
    val requests = mutableListOf<AnnotationRequest>()

    override suspend fun read(
        profile: Profile,
        request: AnnotationRequest,
    ): Outcome<List<ChartEvent.Annotation>> {
        requests += request
        return answer(request)
    }
}
