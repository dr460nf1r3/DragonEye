package org.dr460nf1r3.dragoneye.core.logs.logql

import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher

/** One condition on a label for all lines of a query. */
public sealed interface LogqlFilter {
    public val label: String

    /** False if the filter cannot be a part of a query. A label has no quotes in LogQL, so it can only be a name. */
    public val isValid: Boolean get() = LABEL.matches(label)

    /** Compares the text of the label. */
    public data class Text(
        val matcher: LabelMatcher,
    ) : LogqlFilter {
        override val label: String get() = matcher.name

        override fun toString(): String = matcher.toString()
    }

    /** Compares the label as a number, a duration or a size. The [sign] is `<`, `<=`, `>` or `>=`. */
    public data class Amount(
        override val label: String,
        val sign: String,
        /** For example `10`, `1m30s` or `5KiB`. */
        val value: String,
    ) : LogqlFilter {
        /** LogQL has no quotes for an amount, so any other text would become a part of the query. */
        override val isValid: Boolean get() = super.isValid && AMOUNT.matches(value)

        override fun toString(): String = label + sign + value
    }

    private companion object {
        val LABEL = Regex("[a-zA-Z_][a-zA-Z0-9_]*")
        val AMOUNT = Regex("[0-9][0-9a-zA-Z.]*")
    }
}
