package org.dr460nf1r3.dragoneye.relay

import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher

/** What the operator set for one user. */
data class UserLimits(
    val groups: List<String> = emptyList(),
    /** An alert must match all of them. */
    val matchers: List<LabelMatcher> = emptyList(),
    /** Null is the number of the configuration. */
    val maxDevices: Int? = null,
)
