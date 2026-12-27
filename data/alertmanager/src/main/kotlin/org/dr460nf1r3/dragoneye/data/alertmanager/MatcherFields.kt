package org.dr460nf1r3.dragoneye.data.alertmanager

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher.Operation

private val PATTERNS = setOf(Operation.MATCHES, Operation.NOT_MATCHES)
private val POSITIVE = setOf(Operation.EQUALS, Operation.MATCHES)

/** An Alertmanager before version 0.22 does not send `isEqual`. */
@Serializable
internal data class MatcherFields(
    private val name: String,
    private val value: String,
    private val isRegex: Boolean,
    @EncodeDefault
    private val isEqual: Boolean = true,
) {
    constructor(matcher: LabelMatcher) : this(
        name = matcher.name,
        value = matcher.value,
        isRegex = matcher.operation in PATTERNS,
        isEqual = matcher.operation in POSITIVE,
    )

    fun toMatcher(): LabelMatcher {
        val kinds = if (isRegex) PATTERNS else Operation.entries - PATTERNS
        val operation = kinds.first { isEqual == it in POSITIVE }
        return LabelMatcher(name = name, value = value, operation = operation)
    }
}
