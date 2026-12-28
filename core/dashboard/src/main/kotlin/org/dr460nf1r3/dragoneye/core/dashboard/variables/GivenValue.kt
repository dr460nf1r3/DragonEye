package org.dr460nf1r3.dragoneye.core.dashboard.variables

import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.offeredChoice

private const val ALL_VALUE = "\$__all"
private const val ALL_TEXT = "All"

/**
 * What the [given] value means for this variable. An address has `$__all` or the old name `All` for all options, but
 * each can also be the text of a text box, and `All` can be one of the [options].
 */
internal fun Variable.meaningOf(
    given: VariableValue,
    options: List<VariableOption> = emptyList(),
): VariableValue {
    val names = given.chosenOptions().map { it.value }
    val hasText = offeredChoice.hasAll && ALL_TEXT in names && options.none { it.value == ALL_TEXT }
    return when {
        this is Variable.Textbox -> {
            if (given ==
                VariableValue.All
            ) {
                VariableValue.Chosen(listOf(optionOf(ALL_VALUE)))
            } else {
                given
            }
        }

        ALL_VALUE in names || hasText -> {
            VariableValue.All
        }

        else -> {
            given
        }
    }
}

/**
 * The value of the [variable] after a link or the user set it to [given]. It also counts if it is not an option, until
 * the options load again. An empty selection stays empty. A constant, a switch and a variable of an unknown type
 * only take a value that they have.
 * Ported from `packages/scenes/src/variables/variants/MultiValueVariable.ts` of Grafana Scenes 9.3.0 (Apache-2.0).
 */
internal fun Offer.accept(
    variable: Variable,
    given: VariableValue,
): VariableValue = acceptMeaning(variable, variable.meaningOf(given, options))

private fun Offer.acceptMeaning(
    variable: Variable,
    given: VariableValue,
): VariableValue {
    val choice = variable.offeredChoice
    val values = (given as? VariableValue.Chosen)?.options.orEmpty()
    val isFixed = variable is Variable.Constant || variable is Variable.Unsupported || variable is Variable.Switch
    return when {
        isFixed -> choose(variable, given.takeIf { values.any { option -> find(option) != null } } ?: variable.saved)
        values.isEmpty() -> if (given is VariableValue.Chosen) given else choose(variable, given)
        choice.hasAll && values.map { it.value } == listOf(choice.allValue) -> VariableValue.All
        choice.isMulti -> VariableValue.Chosen(values.map(::optionFor).distinct())
        else -> VariableValue.Chosen(listOf(optionFor(values.first())))
    }
}

private fun Offer.optionFor(given: VariableOption): VariableOption = find(given) ?: given
