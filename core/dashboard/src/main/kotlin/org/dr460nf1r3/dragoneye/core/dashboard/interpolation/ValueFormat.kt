package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.dashboard.model.selectionText

private const val QUOTE = "\""
private const val ALL_TEXT = "All"
private const val ALL_VALUE = "\$__all"

/** How a value becomes a part of a text. The names are the ones that Grafana has after the colon of a reference. */
internal enum class ValueFormat {
    /** The default in an expression. The data source of Grafana calculates it in the browser, so the app must do it. */
    PROMETHEUS {
        override fun format(value: ReferencedValue): String =
            value.allText
                ?: if (value.isPattern) {
                    alternatives(value.values.map(::escapePrometheusPattern))
                } else {
                    value.joined { escapePrometheusString(it) }
                }
    },

    /** The default in an expression of Loki, which has the same reason. */
    LOKI {
        override fun format(value: ReferencedValue): String = value.allText ?: lokiText(value)
    },
    REGEX {
        override fun format(value: ReferencedValue): String =
            value.allText ?: alternatives(value.values.map(::escapePattern))
    },
    PIPE {
        override fun format(value: ReferencedValue): String = value.allText ?: value.values.joinToString("|")
    },
    CSV {
        override fun format(value: ReferencedValue): String = value.allText ?: value.joined { it }
    },
    RAW {
        override fun format(value: ReferencedValue): String = value.allText ?: value.joined { it }
    },
    SINGLEQUOTE {
        override fun format(value: ReferencedValue): String =
            value.allText ?: value.joined { "'" + it.replace("'", newValue = """\'""") + "'" }
    },
    DOUBLEQUOTE {
        override fun format(value: ReferencedValue): String =
            value.allText ?: value.joined { QUOTE + it.replace(QUOTE, newValue = """\$QUOTE""") + QUOTE }
    },
    JSON {
        override fun format(value: ReferencedValue): String =
            value.allText ?: if (value.isList) Json.encodeToString(value.values) else value.joined { it }
    },
    GLOB {
        override fun format(value: ReferencedValue): String = value.allText ?: value.glob()
    },
    TEXT {
        override fun format(value: ReferencedValue): String =
            if (value.isAll) ALL_TEXT else value.options.selectionText()
    },
    QUERYPARAM {
        override fun format(value: ReferencedValue): String {
            val values = if (value.isAll) listOf(ALL_VALUE) else value.values
            return values.joinToString("&") { "var-${value.name}=${encode(it)}" }
        }
    },
    PERCENTENCODE {
        override fun format(value: ReferencedValue): String =
            encode(value.allText ?: value.glob(isBraced = value.isList))
    },
    URIENCODE {
        override fun format(value: ReferencedValue): String =
            value.allText ?: encodeLink(value.glob(isBraced = value.isList))
    },
    CUSTOMQUERYPARAM {
        override fun format(value: ReferencedValue): String = format(value, arguments = emptyList())

        override fun format(
            value: ReferencedValue,
            arguments: List<String>,
        ): String {
            val name = encode(arguments.firstOrNull()?.ifEmpty { null } ?: value.name)
            val prefix = encode(arguments.getOrNull(1).orEmpty())
            return value.allText ?: value.values.joinToString("&") { "$name=$prefix${encode(it)}" }
        }
    },
    JOIN {
        override fun format(value: ReferencedValue): String = CSV.format(value)

        override fun format(
            value: ReferencedValue,
            arguments: List<String>,
        ): String = value.allText ?: value.values.joinToString(arguments.firstOrNull() ?: ",")
    },
    DISTRIBUTED {
        override fun format(value: ReferencedValue): String =
            value.allText ?: value.values.joinToString(",${value.name}=")
    },
    HTML {
        override fun format(value: ReferencedValue): String =
            value.allText ?: escapeHtml(value.values.joinToString(", "))
    },
    LUCENE {
        override fun format(value: ReferencedValue): String =
            value.allText ?: if (value.isList) {
                value.values.joinToString(" OR ", prefix = "(", postfix = ")") { QUOTE + escapeLucene(it) + QUOTE }
            } else {
                value.joined(::escapeLucene)
            }
    },
    SQLSTRING {
        override fun format(value: ReferencedValue): String =
            value.allText ?: value.joined { "'" + escapeSql(it) + "'" }
    },
    ;

    abstract fun format(value: ReferencedValue): String

    /** The [arguments] are the parts after the name, as in `${job:join:;}`. Most formats have none. */
    open fun format(
        value: ReferencedValue,
        arguments: List<String>,
    ): String = format(value)

    companion object {
        private const val ARGUMENT_SIGN = ':'
        private val NAMED = entries - setOf(PROMETHEUS, LOKI)

        /** Formats by the [name] in a reference. Grafana also uses the glob format for a name that it does not know. */
        fun format(
            name: String,
            value: ReferencedValue,
        ): String {
            val parts = name.split(ARGUMENT_SIGN)
            val format = NAMED.find { it.name.equals(parts.first(), true) } ?: GLOB
            return format.format(value, arguments = parts.drop(1))
        }
    }
}

private fun ReferencedValue.joined(change: (String) -> String): String = values.joinToString(",", transform = change)

private fun ReferencedValue.glob(isBraced: Boolean = values.size > 1): String =
    if (isBraced) values.joinToString(",", prefix = "{", postfix = "}") else joined { it }

private fun alternatives(patterns: List<String>): String =
    patterns.singleOrNull() ?: patterns.joinToString("|", prefix = "(", postfix = ")")
