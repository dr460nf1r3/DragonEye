package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue

internal class VariableParser(
    private val names: DataSourceNames,
) {
    fun parseAll(variables: List<JsonObject>): List<Variable> = withMergedGroups(variables).mapNotNull(::parse)

    /** Null if the variable has no name, because then no query can use it. */
    fun parse(variable: JsonObject): Variable? {
        val common = commonOf(variable) ?: return null
        return when (val type = variable.text("type").orEmpty()) {
            QUERY -> {
                queryOf(variable, common)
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

            "switch" -> {
                switchOf(variable, common)
            }

            "adhoc" -> {
                filtersOf(variable, common)
            }

            else -> {
                common.unsupported(type)
            }
        }
    }

    private fun customOf(
        variable: JsonObject,
        common: VariableCommon,
    ) = Variable.Custom(
        name = common.name,
        label = common.label,
        isHidden = common.isHidden,
        saved = common.saved,
        options = customOptions(variable),
        choice = choiceOf(variable),
        traits = common.traits,
    )

    private fun queryOf(
        variable: JsonObject,
        common: VariableCommon,
    ): Variable.Query {
        val query = variable.group(QUERY)
        return Variable.Query(
            name = common.name,
            label = common.label,
            isHidden = common.isHidden,
            saved = common.saved,
            sourceUid = names.sourceOf(variable),
            query = variable.text(QUERY) ?: query.text(QUERY).orEmpty(),
            regex = variable.filledText("regex"),
            sort = sortOf(variable.whole("sort") ?: 0),
            hasTimeRefresh = variable.whole("refresh") == ON_TIME_CHANGE,
            choice = choiceOf(variable),
            queryFields = query.flatTexts() - setOf(QUERY, "refId"),
            isTextFiltered = variable.text("regexApplyTo") == "text",
            fixed = fixedOptions(variable),
            traits = common.traits,
        )
    }

    private fun switchOf(
        variable: JsonObject,
        common: VariableCommon,
    ): Variable.Switch {
        val options = variable.groups("options").map { it.text("value") }
        return Variable.Switch(
            name = common.name,
            label = common.label,
            isHidden = common.isHidden,
            saved = common.saved,
            onValue = variable.text("enabledValue") ?: options.firstOrNull() ?: "true",
            offValue = variable.text("disabledValue") ?: options.getOrNull(1) ?: "false",
            traits = common.traits,
        )
    }

    private fun filtersOf(
        variable: JsonObject,
        common: VariableCommon,
    ) = Variable.Filters(
        name = common.name,
        label = common.label,
        isHidden = common.isHidden,
        saved = filteredBy(variable),
        sourceUid = names.sourceOf(variable),
        base = baseFilters(variable),
        labels = labelsToFilter(variable),
        hasGroups = variable.flag("enableGroupBy") == true,
        oldGroupName = variable.filledText(OLD_GROUP_NAME),
        traits = common.traits,
    )

    private fun dataSourceOf(
        variable: JsonObject,
        common: VariableCommon,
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
            traits = common.traits,
        )
    }

    private fun VariableValue.Chosen.withSourceUids() =
        VariableValue.Chosen(options.map { it.copy(value = names.uidOf(it.value)) })

    private fun intervalOf(
        variable: JsonObject,
        common: VariableCommon,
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
            options = intervalSteps(variable.text(QUERY) ?: stepsOf(variable) ?: DEFAULT_STEPS),
            automatic = automatic.takeIf { variable.flag("auto") == true },
            traits = common.traits,
        )
    }

    private fun DataSourceNames.sourceOf(variable: JsonObject): String = uidOf(variable["datasource"]) ?: default

    private fun defaultText(variable: JsonObject): VariableValue? =
        variable.text(QUERY)?.let { VariableValue.Chosen(listOf(VariableOption(text = it, value = it))) }

    private companion object {
        const val QUERY = "query"
        const val DEFAULT_STEPS = "1m,10m,30m,1h,6h,12h,1d,7d,14d,30d"
        const val DEFAULT_AUTOMATIC_STEPS = 30
        const val DEFAULT_AUTOMATIC_MINIMUM = "10s"

        /** The value of `refresh` for a variable whose options depend on the time range. */
        const val ON_TIME_CHANGE = 2
    }
}
