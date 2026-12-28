package org.dr460nf1r3.dragoneye.data.loki

import org.dr460nf1r3.dragoneye.core.dashboard.SourceVariables

private val LABEL_NAMES = Regex("""label_names\(\)[ \t\r\n]*""")
private val LABEL_VALUES = Regex("""label_values\((?:(.+),[ \t\r\n]*)?([a-zA-Z_$][a-zA-Z0-9_]*)\)[ \t\r\n]*""")
private const val EMPTY_SELECTOR = "{}"

/**
 * What a variable asks Loki for.
 * Ported from `src/migrations/variableQueryMigrations.ts` and `src/datasource.ts` of the Loki plugin 13.2.5 of Grafana
 * (AGPL-3.0-only).
 */
internal sealed interface LokiVariableQuery {
    data object Names : LokiVariableQuery

    data class Values(
        val label: String,
        val selector: String?,
    ) : LokiVariableQuery

    /** The values of a field in the lines, which Loki finds without a parser in the [query]. */
    data class FieldValues(
        val field: String,
        val query: String,
    ) : LokiVariableQuery

    companion object {
        /** Null if the variable has no options, because its query is not complete or has an unknown function. */
        fun parse(query: SourceVariables.Query): LokiVariableQuery? {
            val label = query.fields["label"].orEmpty().trim()
            val stream = query.fields["stream"].orEmpty().trim()
            val type = query.fields["type"]
            return when {
                type == "0" -> {
                    Names
                }

                type == "2" -> {
                    FieldValues(field = label, query = stream).takeIf {
                        label.isNotEmpty() && stream.isSelecting()
                    }
                }

                label.isNotEmpty() -> {
                    valuesOf(label, stream)
                }

                else -> {
                    ofText(query.text)
                }
            }
        }

        // An older dashboard has the query as a text.
        private fun ofText(text: String): LokiVariableQuery? =
            if (LABEL_NAMES.matches(text)) {
                Names
            } else {
                LABEL_VALUES.matchEntire(text)?.run { valuesOf(label = groupValues[2], stream = groupValues[1]) }
            }

        private fun valuesOf(
            label: String,
            stream: String,
        ) = Values(label, stream.takeIf { it.isSelecting() })

        private fun String.isSelecting() = isNotEmpty() && this != EMPTY_SELECTOR
    }
}
