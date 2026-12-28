package org.dr460nf1r3.dragoneye.core.query.rule

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

public interface RuleSource {
    /** The groups in the order of Prometheus. */
    public suspend fun rules(profile: Profile): Outcome<List<RuleGroup>>
}
