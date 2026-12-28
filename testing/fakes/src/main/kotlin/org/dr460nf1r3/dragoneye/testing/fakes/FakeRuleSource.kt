package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.query.rule.RuleGroup
import org.dr460nf1r3.dragoneye.core.query.rule.RuleSource

class FakeRuleSource(
    /** Each call fails with this error while it is not null. */
    var error: StackError? = null,
) : RuleSource {
    val groups = mutableListOf<RuleGroup>()

    override suspend fun rules(profile: Profile): Outcome<List<RuleGroup>> = error.orElse { groups.toList() }
}
