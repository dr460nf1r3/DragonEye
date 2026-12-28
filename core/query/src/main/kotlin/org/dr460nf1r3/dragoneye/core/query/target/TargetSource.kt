package org.dr460nf1r3.dragoneye.core.query.target

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

public interface TargetSource {
    /** The targets that Prometheus reads now. It does not give those that its configuration drops. */
    public suspend fun targets(profile: Profile): Outcome<List<ScrapeTarget>>
}
