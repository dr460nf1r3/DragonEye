package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target

/** What decides where a string of a query starts and ends, and how a value without a format looks in it. */
internal enum class QueryLanguage {
    PROMQL {
        override fun format(
            value: ReferencedValue,
            form: StringForm,
        ): String = promqlText(value, form)
    },
    LOGQL {
        override fun format(
            value: ReferencedValue,
            form: StringForm,
        ): String = lokiText(value, form)
    },

    /** A formula of Grafana, for example `$A / 2`. */
    MATH {
        override fun format(
            value: ReferencedValue,
            form: StringForm,
        ): String = ValueFormat.GLOB.format(value)
    },
    SQL {
        override fun format(
            value: ReferencedValue,
            form: StringForm,
        ): String = ValueFormat.GLOB.format(value)

        override fun formOf(quote: Char): StringForm =
            when (quote) {
                '\'' -> StringForm.SQL_SINGLE
                '"' -> StringForm.SQL_DOUBLE
                else -> StringForm.SQL_NAME
            }
    }, ;

    abstract fun format(
        value: ReferencedValue,
        form: StringForm,
    ): String

    open fun formOf(quote: Char): StringForm =
        when (quote) {
            '\'' -> StringForm.SINGLE
            '`' -> StringForm.RAW
            else -> StringForm.QUOTED
        }
}

/** The language of the query itself. */
internal val Target.language: QueryLanguage
    get() =
        when {
            isServerExpression -> if (model["type"] == JsonPrimitive("sql")) QueryLanguage.SQL else QueryLanguage.MATH
            loki == null -> QueryLanguage.PROMQL
            else -> QueryLanguage.LOGQL
        }
