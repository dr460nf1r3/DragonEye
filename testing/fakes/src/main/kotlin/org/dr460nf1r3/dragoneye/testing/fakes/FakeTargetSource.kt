package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.query.target.ScrapeTarget
import org.dr460nf1r3.dragoneye.core.query.target.TargetSource

class FakeTargetSource(
    /** Each call fails with this error while it is not null. */
    var error: StackError? = null,
) : TargetSource {
    val targets = mutableListOf<ScrapeTarget>()

    override suspend fun targets(profile: Profile): Outcome<List<ScrapeTarget>> = error.orElse { targets.toList() }
}
