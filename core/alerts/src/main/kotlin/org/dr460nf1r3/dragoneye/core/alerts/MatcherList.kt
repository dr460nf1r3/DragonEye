package org.dr460nf1r3.dragoneye.core.alerts

/** The most matchers in one list. The app and the relay both check it. */
public const val MAX_MATCHERS: Int = 50

private const val MAX_LENGTH = 1_000

private const val MAX_STEPS = 5_000

/** An empty list matches each alert. */
public fun List<LabelMatcher>.matchAll(labels: Map<String, String>): Boolean = all { it.matches(labels) }

/** False if the relay refuses the list, because a matcher is not valid or the list is too large. */
public fun List<LabelMatcher>.isPermitted(): Boolean =
    size <= MAX_MATCHERS &&
        all { it.name.length <= MAX_LENGTH && it.value.length <= MAX_LENGTH } &&
        hasSmallPatterns() &&
        all(LabelMatcher::isValid)

/**
 * False if the regular expressions need too much memory. A compiled one has steps of about 70 bytes, and a repetition
 * such as `x{1000}` makes many of them from a short text. This stops at the first one above the limit and compiles no
 * long text, so it never compiles all of a list that is too large.
 */
public fun List<LabelMatcher>.hasSmallPatterns(): Boolean {
    var steps = 0
    return filter { it.isRegularExpression }.all { matcher ->
        val isShort = matcher.value.length <= MAX_LENGTH
        if (isShort) steps += matcher.pattern?.programSize() ?: 0
        isShort && steps <= MAX_STEPS
    }
}

private val LabelMatcher.isRegularExpression: Boolean
    get() = operation == LabelMatcher.Operation.MATCHES || operation == LabelMatcher.Operation.NOT_MATCHES
