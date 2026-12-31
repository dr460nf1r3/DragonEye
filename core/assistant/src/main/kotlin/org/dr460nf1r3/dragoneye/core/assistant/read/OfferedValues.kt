package org.dr460nf1r3.dragoneye.core.assistant.read

import org.dr460nf1r3.dragoneye.core.assistant.tool.fail
import org.dr460nf1r3.dragoneye.core.assistant.tool.orFail
import org.dr460nf1r3.dragoneye.core.assistant.tool.shortLine
import org.dr460nf1r3.dragoneye.core.dashboard.PanelReader
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelList
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.offeredChoice
import org.dr460nf1r3.dragoneye.core.dashboard.model.select
import org.dr460nf1r3.dragoneye.core.model.Profile

private const val ALL = "All"
private const val SHOWN_VALUES = 30

/**
 * Chooses the values of variables for the model. Only a value that the dashboard offers is accepted, because another
 * one could change the text of a query.
 */
internal class OfferedValues(
    private val reader: PanelReader,
    private val profile: Profile,
    private val uid: String,
    private val window: TimeWindow?,
) {
    /** The options of a variable can depend on the ones before it, so each choice resolves the dashboard again. */
    suspend fun choose(values: Map<String, List<String>>): Chosen {
        val first = panels(VariableSelection())
        val names =
            first.view.resolved.variables
                .map { it.variable.name }
        (values.keys - names.toSet()).firstOrNull()?.let { fail("The dashboard has no variable `${shortLine(it)}`.") }
        return names.filter(values::containsKey).fold(Chosen(first, VariableSelection())) { chosen, name ->
            val resolved = chosen.panels.view.resolved
            val variable = resolved.variables.first { it.variable.name == name }
            val value = valueOf(variable, values.getValue(name))
            val selection = resolved.select(chosen.selection, VariableKey(name), value)
            Chosen(panels(selection), selection)
        }
    }

    private suspend fun panels(selection: VariableSelection): PanelList =
        reader.panels(profile = profile, uid = uid, selection = selection, window = window).orFail()

    private fun valueOf(
        variable: ResolvedVariable,
        texts: List<String>,
    ): VariableValue {
        val choice = variable.variable.offeredChoice
        if (choice.hasAll && texts == listOf(ALL)) return VariableValue.All
        val options =
            texts.map { text ->
                variable.options.find { it.value == text } ?: variable.options.find { it.text == text }
                    ?: fail(variable.refusalOf(text))
            }
        val hasTooMany = options.size > 1 && !choice.isMulti
        if (options.isEmpty() || hasTooMany) {
            fail("The variable `${variable.variable.name}` needs one value.")
        }
        return VariableValue.Chosen(options)
    }

    private fun ResolvedVariable.refusalOf(text: String): String {
        val offered = options.take(SHOWN_VALUES).joinToString { shortLine(it.value) }.ifEmpty { "no value" }
        return "The variable `${variable.name}` does not offer `${shortLine(text)}`. It offers: $offered"
    }

    data class Chosen(
        val panels: PanelList,
        val selection: VariableSelection,
    )
}
