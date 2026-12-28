package org.dr460nf1r3.dragoneye.core.dashboard.regex

/** The search for the [expression] was stopped, because it needs too many steps for this text. */
public class SlowRegexException(
    expression: String,
) : IllegalStateException("The regular expression $expression takes too long.")
