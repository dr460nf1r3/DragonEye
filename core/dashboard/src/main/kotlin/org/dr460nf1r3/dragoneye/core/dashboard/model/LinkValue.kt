package org.dr460nf1r3.dragoneye.core.dashboard.model

private const val ALL_VALUE = "\$__all"
private const val ALL_TEXT = "All"

/**
 * What a [value] of a link means for this variable. An address only has texts. `$__all` and the old name `All` stand
 * for all options, but a text box keeps each text, and `All` can be an option of a variable without all options.
 * Ported from `packages/scenes/src/variables/variants/MultiValueVariable.ts` of Grafana Scenes 9.3.0 (Apache-2.0).
 */
internal fun Variable.meaningOf(value: VariableValue): VariableValue {
    val texts = (value as? VariableValue.Chosen)?.options.orEmpty().map { it.value }
    val isOldName = offeredChoice.hasAll && texts.firstOrNull() == ALL_TEXT
    return when {
        this is Variable.Textbox -> if (value == VariableValue.All) textOf(ALL_VALUE) else value
        isOldName || texts.lastOrNull() == ALL_VALUE -> VariableValue.All
        value is VariableValue.Chosen && texts.firstOrNull() == ALL_VALUE -> value.withoutFirst()
        else -> value
    }
}

private fun textOf(text: String) = VariableValue.Chosen(listOf(VariableOption(text = text, value = text)))

private fun VariableValue.Chosen.withoutFirst() = VariableValue.Chosen(options.drop(1))
