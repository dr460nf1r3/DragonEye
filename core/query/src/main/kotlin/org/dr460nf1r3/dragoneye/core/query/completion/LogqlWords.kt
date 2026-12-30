package org.dr460nf1r3.dragoneye.core.query.completion

import org.dr460nf1r3.dragoneye.core.query.completion.Completion.Kind

/** The parts of LogQL that need no request. */
internal object LogqlWords {
    /** The functions for ranges and the aggregations. */
    val functions: List<Completion> by lazy { functionsIn("logql-functions.tsv") }

    /** Loki does not know `$__rate_interval`. */
    val durations: List<Completion> =
        listOf(
            entry(
                Kind.DURATION,
                text = "\$__auto",
                documentation = "The step of a graph, and the whole period of a table",
            ),
            entry(Kind.DURATION, text = "\$__interval", documentation = "The step"),
            entry(Kind.DURATION, text = "\$__range", documentation = "The whole period"),
        ) + listOf("1m", "5m", "10m", "30m", "1h", "1d").map { entry(Kind.DURATION, it) }

    private val lineFilters =
        listOf(
            lineFilter(operator = "|=", documentation = "The line contains the text"),
            lineFilter(operator = "!=", documentation = "The line does not contain the text"),
            lineFilter(operator = "|~", documentation = "The line matches the regular expression"),
            lineFilter(operator = "!~", documentation = "The line does not match the regular expression"),
        )
    private val words =
        listOf(
            "json" to "Makes a label from each JSON field",
            "logfmt" to "Makes a label from each key=value pair",
            "pattern" to "Makes labels from the places in a pattern",
            "regexp" to "Makes labels from the named groups of a regular expression",
            "unpack" to "Unpacks the labels that Promtail packed into the line",
            "line_format" to "Writes the line again from a template",
            "label_format" to "Renames or changes labels",
            "decolorize" to "Removes the ANSI colors from the line",
            "drop" to "Removes labels",
            "keep" to "Removes all other labels",
        ).map { (word, description) -> entry(Kind.KEYWORD, text = word, documentation = description) }
    private val unwrap = entry(Kind.KEYWORD, text = "unwrap", documentation = "Calculates with the number in a label")

    /** The words behind a pipe. Only a query with a range can [unwrap] a label. */
    fun stages(isInFunction: Boolean): List<Completion> = if (isInFunction) words + unwrap else words

    /** What can be behind a selector or a stage. */
    fun pipes(isInFunction: Boolean): List<Completion> {
        val stages =
            stages(isInFunction).map {
                it.copy(label = "| ${it.label}", insertion = "| ${it.insertion}", cursor = it.cursor + 2)
            }
        val range = entry(Kind.DURATION, text = "[\$__auto]", documentation = durations.first().documentation)
        return if (isInFunction) listOf(range) + lineFilters + stages else lineFilters + stages
    }

    private fun lineFilter(
        operator: String,
        documentation: String,
    ): Completion {
        val insertion = "$operator \"\""
        return entry(Kind.KEYWORD, operator, documentation).copy(insertion = insertion, cursor = insertion.length - 1)
    }
}
