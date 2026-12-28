package org.dr460nf1r3.dragoneye.core.dashboard.variables

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.selecting
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

/** The list of the screen stops the app if two of its items have one key. */
class RepeatKeyTest {
    private val row = rowOf(panel("1", title = "\$x and \$y", repeat = "y"), repeat = "x")

    @Test
    fun `an option that is two times in a list gives one copy`() =
        runTest {
            val job = customVariable("job", optionsOf("node"))
            val lists = listOf(optionsOf("\$job", "node"), optionsOf("a", "a"), listOf(named("A"), named("B")))

            val copies =
                lists.map { options ->
                    val list = all("y", options)
                    EngineBench(this).resolve(dashboard(rowOf(panel("1", repeat = "y")), variables = listOf(job, list)))
                }

            assertEquals(listOf(listOf("1/y=node"), listOf("1/y=a"), listOf("1/y=v")), copies.map { it.panelKeys() })
        }

    @Test
    fun `a value that a link has two times gives one copy`() =
        runTest {
            val bench = EngineBench(this).apply { source.answer = { Outcome.Failure(StackError.NotFound) } }
            val list = queryVariable("y", query = "label_values(job)", choice = MULTI_WITH_ALL)
            val dashboard = dashboard(rowOf(panel("1", repeat = "y")), variables = listOf(list))

            val resolved = bench.resolve(dashboard, selecting("y" to chosen("a", "a")))

            assertEquals(listOf("1/y=a"), resolved.panelKeys())
        }

    @Test
    fun `a value that looks like another repeat keeps its own key`() =
        runTest {
            val variables = listOf(all("x", optionsOf("a", "a/y=b")), all("y", optionsOf("c", "b/y=c")))

            assertUniqueKeys(EngineBench(this).resolve(dashboard(row, variables = variables)))
        }

    @Test
    fun `a title that looks like a repeat keeps its own key`() =
        runTest {
            val rows = listOf(rowOf(panel("1"), title = "Env", repeat = "x"), rowOf(panel("1/x=a"), title = "Env/x=a"))
            val named = rows.map { it.copy(key = SectionKey(it.title.orEmpty())) }

            val resolved =
                EngineBench(this)
                    .resolve(dashboard(*named.toTypedArray(), variables = listOf(all("x", optionsOf("a", "b")))))

            assertEquals(3, resolved.rows.distinctBy { it.key }.size)
            assertEquals(listOf("1/x=a", "1/x=b", "1%2Fx=a"), resolved.panelKeys())
        }

    @Test
    fun `the keys are unique for each list of options`() =
        runTest {
            val random = Random(seed = 7)
            repeat(300) {
                val variables = listOf("x", "y").map { name -> all(name, optionsOf(*random.texts())) }
                assertUniqueKeys(EngineBench(this).resolve(dashboard(row, variables = variables)))
            }
        }

    private fun assertUniqueKeys(resolved: ResolvedDashboard) {
        listOf(resolved.rows.map { it.key.value }, resolved.panelKeys()).forEach { keys ->
            assertEquals(keys.distinct(), keys)
        }
        val copies = resolved.rows.flatMap { it.panels }.map { it.scope }
        assertEquals("A copy is missing", copies.distinct().size, copies.size)
    }

    private fun all(
        name: String,
        options: List<VariableOption>,
    ): Variable = customVariable(name = name, options = options, choice = MULTI_WITH_ALL, saved = VariableValue.All)

    private fun named(text: String) = VariableOption(text = text, value = "v")

    private fun ResolvedDashboard.panelKeys() = rows.flatMap { it.panels }.map { it.key.value }

    private fun Random.texts() =
        Array(nextInt(until = 6)) { List(nextInt(until = 5)) { PARTS.random(this) }.joinToString("") }

    private companion object {
        val PARTS = listOf("a", "/", "=", "x", "y", "/y=", "/x=", "%", "%2F", "%25", "2", "F")
    }
}
