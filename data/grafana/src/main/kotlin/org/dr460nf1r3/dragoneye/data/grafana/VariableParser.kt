package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable.Sort.Order
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue

internal class VariableParser(
    private val names: DataSourceNames,
) {
    /** Null if the variable has no name, because then no query can use it. */
    fun parse(variable: JsonObject): Variable? {
        val common = commonOf(variable) ?: return null
        return when (val type = variable.text("type").orEmpty()) {
            QUERY -> {
                queryOf(variable, common) ?: common.unsupported(type)
            }

            "custom" -> {
                customOf(variable, common)
            }

            "constant" -> {
                common.constant(defaultText(variable))
            }

            "textbox" -> {
                common.textbox(defaultText(variable))
            }

            "interval" -> {
                intervalOf(variable, common)
            }

            "datasource" -> {
                dataSourceOf(variable, common)
            }

            else -> {
                common.unsupported(type)
            }
        }
    }

    private fun commonOf(variable: JsonObject): Common? =
        variable.filledText("name")?.let { name ->
            Common(
                name = name,
                label = variable.filledText("label"),
                isHidden = variable.whole("hide") == HIDDEN,
                saved = savedValue(variable),
            )
        }

    private fun customOf(
        variable: JsonObject,
        common: Common,
    ) = Variable.Custom(
        name = common.name,
        label = common.label,
        isHidden = common.isHidden,
        saved = common.saved,
        options = customOptions(variable),
        choice = choiceOf(variable),
    )

    private fun queryOf(
        variable: JsonObject,
        common: Common,
    ): Variable.Query? {
        val query = variable.text(QUERY) ?: variable.group(QUERY).text(QUERY) ?: return null
        return Variable.Query(
            name = common.name,
            label = common.label,
            isHidden = common.isHidden,
            saved = common.saved,
            sourceUid = names.uidOf(variable["datasource"]) ?: names.default,
            query = query,
            regex = variable.filledText("regex"),
            sort = sortOf(variable.whole("sort") ?: 0),
            hasTimeRefresh = variable.whole("refresh") == ON_TIME_CHANGE,
            choice = choiceOf(variable),
        )
    }

    private fun dataSourceOf(
        variable: JsonObject,
        common: Common,
    ): Variable.DataSource {
        val saved = common.saved
        return Variable.DataSource(
            name = common.name,
            label = common.label,
            isHidden = common.isHidden,
            saved = if (saved is VariableValue.Chosen) saved.withSourceUids() else saved,
            sourceType = variable.text(QUERY).orEmpty(),
            regex = variable.filledText("regex"),
            choice = choiceOf(variable),
        )
    }

    private fun VariableValue.Chosen.withSourceUids() =
        VariableValue.Chosen(options.map { it.copy(value = names.uidOf(it.value)) })

    private fun intervalOf(
        variable: JsonObject,
        common: Common,
    ): Variable.Interval {
        val automatic =
            Variable.Interval.Automatic(
                steps = variable.whole("auto_count")?.takeIf { it > 0 } ?: DEFAULT_AUTOMATIC_STEPS,
                minimum = variable.filledText("auto_min") ?: DEFAULT_AUTOMATIC_MINIMUM,
            )
        return Variable.Interval(
            name = common.name,
            label = common.label,
            isHidden = common.isHidden,
            saved = common.saved,
            options = intervalSteps(variable.text(QUERY) ?: DEFAULT_STEPS),
            automatic = automatic.takeIf { variable.flag("auto") == true },
        )
    }

    private fun defaultText(variable: JsonObject): VariableValue? =
        variable.text(QUERY)?.let { VariableValue.Chosen(listOf(VariableOption(text = it, value = it))) }

    private fun choiceOf(variable: JsonObject) =
        Variable.Choice(
            isMulti = variable.flag("multi") == true,
            hasAll = variable.flag("includeAll") == true,
            allValue = variable.filledText("allValue"),
        )

    private fun sortOf(code: Int): Variable.Sort {
        val order = ORDERS.getOrNull((code - 1).floorDiv(2)) ?: Order.NONE
        return Variable.Sort(order, isDescending = order != Order.NONE && code % 2 == 0)
    }

    private fun savedValue(variable: JsonObject): VariableValue? {
        val current = variable.group("current")
        val values = current.texts("value").filter { it.isNotEmpty() }
        val texts = current.texts("text").takeIf { it.size == values.size } ?: values
        return when {
            values.isEmpty() -> null
            ALL in values -> VariableValue.All
            else -> VariableValue.Chosen(texts.zip(values, ::VariableOption))
        }
    }

    /** What all types of variables have. */
    private class Common(
        val name: String,
        val label: String?,
        val isHidden: Boolean,
        val saved: VariableValue?,
    ) {
        fun constant(value: VariableValue?) =
            Variable.Constant(name = name, label = label, isHidden = isHidden, saved = value ?: saved)

        fun textbox(default: VariableValue?) =
            Variable.Textbox(name = name, label = label, isHidden = isHidden, saved = saved ?: default)

        fun unsupported(type: String) =
            Variable.Unsupported(name = name, label = label, isHidden = isHidden, saved = saved, typeName = type)
    }

    private companion object {
        const val QUERY = "query"
        const val DEFAULT_STEPS = "1m,10m,30m,1h,6h,12h,1d,7d,14d,30d"
        const val DEFAULT_AUTOMATIC_STEPS = 30
        const val DEFAULT_AUTOMATIC_MINIMUM = "10s"
        const val ALL = "\$__all"

        /** The value of `hide` for a variable that is not above the dashboard at all. */
        const val HIDDEN = 2

        /** The value of `refresh` for a variable whose options depend on the time range. */
        const val ON_TIME_CHANGE = 2

        /** The code in the dashboard counts from 1 and has an ascending and a descending number for each. */
        val ORDERS =
            listOf(Order.ALPHABETICAL, Order.NUMERICAL, Order.ALPHABETICAL_IGNORE_CASE, Order.NATURAL)
    }
}
