package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.dashboard.model.selectionText

private const val QUOTE = "\""
private const val ALL_TEXT = "All"
private const val ALL_VALUE = "\$__all"
private const val EMPTY_IN_LUCENE = "__empty__"

/** How a value becomes a part of a text. The names are the ones that Grafana has after the colon of a reference. */
internal enum class ValueFormat {
    REGEX {
        override fun format(value: ReferencedValue): String =
            value.fixedText ?: alternatives(value.values.map(::escapePattern))
    },
    PIPE {
        override fun format(value: ReferencedValue): String = value.fixedText ?: value.joined("|")
    },
    CSV {
        override fun format(value: ReferencedValue): String = value.fixedText ?: value.joined()
    },
    RAW {
        override fun format(value: ReferencedValue): String = value.fixedText ?: value.joined()
    },
    SINGLEQUOTE {
        override fun format(value: ReferencedValue): String =
            value.fixedText ?: value.joined { quoted(it, quote = '\'') }
    },
    DOUBLEQUOTE {
        override fun format(value: ReferencedValue): String =
            value.fixedText ?: value.joined { quoted(it, quote = '"') }
    },
    JSON {
        override fun format(value: ReferencedValue): String =
            value.fixedText ?: if (value.isList) Json.encodeToString(value.values) else value.joined()
    },
    GLOB {
        override fun format(value: ReferencedValue): String = value.fixedText ?: value.glob()
    },
    TEXT {
        override fun format(value: ReferencedValue): String =
            if (value.isAll) ALL_TEXT else value.fixedText ?: value.options.selectionText()
    },
    QUERYPARAM {
        override fun format(value: ReferencedValue): String {
            val values = value.inAddress ?: if (value.isAll) listOf(ALL_VALUE) else value.values.ifEmpty { listOf("") }
            val name = encode(value.name)
            return value.joined("&", values) { "var-$name=${encode(it)}" }
        }
    },
    PERCENTENCODE {
        override fun format(value: ReferencedValue): String =
            encode(value.fixedText ?: value.glob(isBraced = value.isList))
    },
    URIENCODE {
        override fun format(value: ReferencedValue): String =
            value.fixedText ?: encodeLink(value.glob(isBraced = value.isList))
    },
    CUSTOMQUERYPARAM {
        override fun format(value: ReferencedValue): String = format(value, arguments = emptyList())

        override fun format(
            value: ReferencedValue,
            arguments: List<String>,
        ): String {
            val name = encode(arguments.firstOrNull()?.ifEmpty { null } ?: value.name)
            val prefix = encode(arguments.getOrNull(1).orEmpty())
            return value.fixedText ?: value.joined("&") { "$name=$prefix${encode(it)}" }
        }
    },
    JOIN {
        override fun format(value: ReferencedValue): String = CSV.format(value)

        override fun format(
            value: ReferencedValue,
            arguments: List<String>,
        ): String = value.fixedText ?: value.joined(arguments.firstOrNull() ?: ",")
    },
    DISTRIBUTED {
        override fun format(value: ReferencedValue): String = value.fixedText ?: value.joined(",${value.name}=")
    },
    HTML {
        override fun format(value: ReferencedValue): String = value.fixedText ?: escapeHtml(value.joined(", "))
    },
    LUCENE {
        override fun format(value: ReferencedValue): String =
            value.fixedText ?: when {
                !value.isList -> {
                    value.joined(change = ::escapeLucene)
                }

                value.values.isEmpty() -> {
                    EMPTY_IN_LUCENE
                }

                else -> {
                    value.values.joinToString(" OR ", prefix = "(", postfix = ")") {
                        QUOTE + escapeLucene(it) + QUOTE
                    }
                }
            }
    },
    SQLSTRING {
        override fun format(value: ReferencedValue): String =
            value.fixedText ?: value.joined { "'" + escapeSql(it) + "'" }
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

        /** The format with the [name]. Null for a name that Grafana does not know, which has the glob format. */
        fun named(name: String): ValueFormat? =
            entries.find { it.name.equals(name.substringBefore(ARGUMENT_SIGN), ignoreCase = true) }

        /** True if the format with the [name] makes a string of a query with all its escapes. */
        fun isQuoted(name: String): Boolean = named(name) in setOf(SINGLEQUOTE, DOUBLEQUOTE)

        /** Formats by the [name] in a reference. Grafana also uses the glob format for a name that it does not know. */
        fun format(
            name: String,
            value: ReferencedValue,
        ): String {
            val parts = name.split(ARGUMENT_SIGN)
            val format = named(name) ?: GLOB
            return format.format(value, arguments = parts.drop(1))
        }
    }
}

/** The text of a value that is already a part of a query, so no format escapes it. */
internal val ReferencedValue.partOfQuery: String? get() = if (isExpression) values.single() else fixedText

/**
 * The [values] in one text. It stops after the room of the text, because an author can choose a long [separator], and
 * the text then has it one time for each value.
 */
internal fun ReferencedValue.joined(
    separator: String = ",",
    values: List<String> = this.values,
    change: (String) -> String = { it },
): String =
    buildString {
        for ((index, value) in values.withIndex()) {
            if (length > room) break
            if (index > 0) append(separator)
            append(change(value))
        }
    }

private fun ReferencedValue.glob(isBraced: Boolean = values.size > 1): String =
    if (isBraced) values.joinToString(",", prefix = "{", postfix = "}") else joined()

internal fun alternatives(patterns: List<String>): String =
    patterns.singleOrNull() ?: patterns.joinToString("|", prefix = "(", postfix = ")")
