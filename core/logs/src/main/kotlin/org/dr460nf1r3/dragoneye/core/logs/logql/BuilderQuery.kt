package org.dr460nf1r3.dragoneye.core.logs.logql

import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.matches

private val LABEL_NAME = Regex("[a-zA-Z_:][a-zA-Z0-9_:]*")

/** A log query that the builder can show. */
public data class BuilderQuery(
    /** The stream selector. A stream must match all of them. */
    val matchers: List<LabelMatcher> = emptyList(),
    val lineFilters: List<LineFilter> = emptyList(),
    /** The filters after the pipe, which also find structured metadata. */
    val labelFilters: List<LabelMatcher> = emptyList(),
) {
    /** Loki refuses a selector in which each matcher also accepts a stream without its label. */
    val isRunnable: Boolean
        get() =
            matchers.any { !it.matches(emptyMap()) } &&
                lineFilters.all { it.isValid } &&
                (matchers + labelFilters).all { it.isValid && LABEL_NAME.matches(it.name) }

    /**
     * The LogQL text. All parts are filters, so their order does not change the result. The line filters come first,
     * because Loki then reads the labels of fewer lines.
     */
    override fun toString(): String =
        (listOf(matchers.joinToString(prefix = "{", postfix = "}")) + lineFilters + labelFilters.map { "| $it" })
            .joinToString(" ")
}

/** Null if the text has something that the builder cannot show, for example a parser, or if it is not valid. */
public fun String.toBuilderQuery(): BuilderQuery? = BuilderQueryReader(this).read()

/** False for a name that a selector cannot have, or that the builder cannot read again, for example `json`. */
public fun isLabelName(name: String): Boolean {
    val query = BuilderQuery(listOf(LabelMatcher(name = name, value = "x")))
    return query.isRunnable && query.toString().toBuilderQuery() == query
}
