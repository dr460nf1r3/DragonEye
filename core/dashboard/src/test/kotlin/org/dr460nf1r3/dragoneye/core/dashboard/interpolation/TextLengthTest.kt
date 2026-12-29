package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableProblem
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.variables.MULTI_WITH_ALL
import org.dr460nf1r3.dragoneye.core.dashboard.variables.customVariable
import org.dr460nf1r3.dragoneye.core.dashboard.variables.optionsOf
import org.dr460nf1r3.dragoneye.core.dashboard.viewOf
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val STEPS = 40

/** Each variable has the next one two times, so the last text has 2^40 signs without a limit. */
class TextLengthTest {
    private val names = List(STEPS) { "c$it" }

    @Test
    fun `constants that use each other cannot fill the memory`() =
        runTest {
            val constants =
                names.mapIndexed { index, name ->
                    val text = names.getOrNull(index + 1)?.let { "\$$it\$$it" } ?: "x"
                    Variable.Constant(name = name, label = null, isHidden = true, saved = chosen(text))
                }

            val resolved = EngineBench(this).resolve(dashboard(variables = constants)).variables

            val failed = VariableProblem.Failed(StackError.TextTooLong)
            assertEquals(failed, resolved.first().problem)
            assertTrue(resolved.sumOf { it.options.sumOf { option -> option.value.length } } < 3 * MOST_SIGNS)
        }

    @Test
    fun `texts for All that use each other cannot do it either`() =
        runTest {
            listOf("x", "").forEach { end ->
                val customs =
                    names.mapIndexed { index, name ->
                        val text =
                            names.getOrNull(index + 1)?.let { "\${$it:raw}\${$it:raw}" } ?: end.ifEmpty { "\$gone" }
                        customVariable(
                            name = name,
                            options = optionsOf("a"),
                            choice = MULTI_WITH_ALL.copy(allValue = text),
                            saved = VariableValue.All,
                        )
                    }
                val bench = EngineBench(this)
                val panel = panel("1", expression = "\$c0", title = "\${c0:raw} x")
                val resolved = bench.resolve(dashboard(rowOf(panel), variables = customs))

                val state =
                    bench.viewer
                        .panels(viewOf(resolved, "1"))
                        .last()
                        .getValue(PanelKey("1"))

                assertEquals(StackError.TextTooLong, (state as PanelState.Failed).error)
                assertEquals(
                    "\${c0:raw} x",
                    resolved.rows
                        .single()
                        .panels
                        .single()
                        .title,
                )
            }
        }
}
