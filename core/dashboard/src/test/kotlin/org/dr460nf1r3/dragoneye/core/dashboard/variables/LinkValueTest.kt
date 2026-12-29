package org.dr460nf1r3.dragoneye.core.dashboard.variables

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.startSelection
import org.dr460nf1r3.dragoneye.core.dashboard.selecting
import org.junit.Assert.assertEquals
import org.junit.Test

private const val ALL = "\$__all"

/**
 * An address must give the same values as in Grafana.
 * Ported from `packages/scenes/src/variables/variants/MultiValueVariable.test.ts` of Grafana Scenes 9.3.0 (Apache-2.0).
 */
class LinkValueTest {
    private val options = listOf(VariableOption(text = "A", value = "1"), VariableOption(text = "B", value = "2"))
    private val one = customVariable("test", options)

    @Test
    fun `updates the value for a single value and for an array`() =
        runTest {
            assertEquals(chosenOf(options[1]), EngineBench(this).open(one, "2"))
            assertEquals(chosenOf(options[1], options[0]), EngineBench(this).open(one.copy(choice = MULTI), "2", "1"))
        }

    @Test
    fun `reads the old name of All`() =
        runTest {
            val withAll = one.copy(choice = MULTI_WITH_ALL.copy(isMulti = false))

            assertEquals(VariableValue.All, EngineBench(this).open(withAll, "All"))
            assertEquals(VariableValue.All, EngineBench(this).open(one.copy(choice = MULTI_WITH_ALL), "All"))
        }

    @Test
    fun `reads the custom value of All`() =
        runTest {
            assertEquals(
                VariableValue.All,
                EngineBench(this).open(one.copy(choice = MULTI_WITH_ALL.copy(allValue = ".*")), ".*"),
            )
        }

    @Test
    fun `finds the option by its label`() =
        runTest {
            assertEquals(chosenOf(options[1]), EngineBench(this).open(one, "B"))
        }

    /** The upstream suite has no case for the places of All in `handleLegacyUrlAllValue` and `changeValueTo`. */
    @Test
    fun `the first old name wins over an option with that name, and the last value All replaces all others`() =
        runTest {
            val variable = customVariable("test", optionsOf("a", "All"), MULTI_WITH_ALL)
            val expected =
                mapOf(
                    listOf("All") to VariableValue.All,
                    listOf("All", "a") to VariableValue.All,
                    listOf("a", "All") to chosen("a", "All"),
                    listOf(ALL) to VariableValue.All,
                    listOf("a", ALL) to VariableValue.All,
                    listOf(ALL, "a") to chosen("a"),
                )

            assertEquals(
                expected,
                expected.mapValues { (texts, _) -> EngineBench(this).open(variable, *texts.toTypedArray()) },
            )
        }

    private fun chosenOf(vararg options: VariableOption) = VariableValue.Chosen(options.toList())

    private suspend fun EngineBench.open(
        variable: Variable,
        vararg texts: String,
    ): VariableValue {
        val dashboard = dashboard(variables = listOf(variable))
        val link = selecting(variable.name to chosen(*texts)).copy(fromLink = setOf(variable.name))
        return resolve(dashboard, dashboard.startSelection(kept = null, link = link))
            .variables
            .single()
            .value
    }
}
