package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable.Sort.Order
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableTraits
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue

private const val ALL = "\$__all"

// The value of `hide` for a variable that is not above the dashboard at all.
private const val HIDDEN = 2

// The other values of `hide`.
private val PLACES = mapOf(1 to VariableTraits.Place.CHIP_WITHOUT_LABEL, 3 to VariableTraits.Place.MENU)

// The code in the dashboard counts from 1 and has an ascending and a descending number for each.
private val ORDERS =
    listOf(Order.ALPHABETICAL, Order.NUMERICAL, Order.ALPHABETICAL_IGNORE_CASE, Order.NATURAL)

/** What all types of variables have. */
internal class VariableCommon(
    val name: String,
    val label: String?,
    val isHidden: Boolean,
    val saved: VariableValue?,
    val traits: VariableTraits,
) {
    fun constant(value: VariableValue?) =
        Variable.Constant(name = name, label = label, isHidden = isHidden, saved = value ?: saved, traits = traits)

    fun textbox(default: VariableValue?) =
        Variable.Textbox(name = name, label = label, isHidden = isHidden, saved = saved ?: default, traits = traits)

    fun unsupported(type: String) =
        Variable.Unsupported(
            name = name,
            label = label,
            isHidden = isHidden,
            saved = saved,
            typeName = type,
            traits = traits,
        )
}

internal fun commonOf(variable: JsonObject): VariableCommon? =
    variable.filledText("name")?.let { name ->
        VariableCommon(
            name = name,
            label = variable.filledText("label"),
            isHidden = variable.whole("hide") == HIDDEN,
            saved = savedValue(variable),
            traits = traitsOf(variable),
        )
    }

private fun traitsOf(variable: JsonObject) =
    VariableTraits(
        description = variable.filledText("description"),
        place = PLACES[variable.whole("hide")] ?: VariableTraits.Place.CHIP,
        isInLinks = variable.flag("skipUrlSync") != true,
        hasFreeInput = variable.flag("allowCustomValue") != false,
    )

internal fun choiceOf(variable: JsonObject) =
    Variable.Choice(
        isMulti = variable.flag("multi") == true,
        hasAll = variable.flag("includeAll") == true,
        allValue = variable.filledText("allValue"),
    )

internal fun sortOf(code: Int): Variable.Sort {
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
