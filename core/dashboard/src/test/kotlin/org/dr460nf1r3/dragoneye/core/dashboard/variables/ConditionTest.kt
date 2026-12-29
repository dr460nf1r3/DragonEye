package org.dr460nf1r3.dragoneye.core.dashboard.variables

import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.LAST_HOUR
import org.dr460nf1r3.dragoneye.core.dashboard.START
import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.Condition
import org.dr460nf1r3.dragoneye.core.dashboard.model.Condition.OnVariable.Comparison
import org.dr460nf1r3.dragoneye.core.dashboard.model.Conditions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.isVisibleWith
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.periodOf
import org.dr460nf1r3.dragoneye.core.dashboard.result
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.selecting
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Ported from
 * `public/app/features/dashboard-scene/conditional-rendering/conditions/ConditionalRenderingVariable.test.tsx`
 * of Grafana 13.4.0 (AGPL-3.0-only). The upstream tests have only the first two cases.
 */
class ConditionTest {
    @Test
    fun `a pattern can ignore the case`() =
        deciding(
            matches("(?i)prod") to true,
            matches("(?i)staging") to false,
            value = chosen("PROD"),
        )

    @Test
    fun `a pattern reads the case without a flag`() = deciding(matches("PROD") to false, value = chosen("prod"))

    @Test
    fun `a pattern that is not valid hides nothing`() =
        deciding(
            matches("(") to true,
            Condition.OnVariable(ENV, Comparison.NOT_MATCHES, "(") to true,
            value = chosen("prod"),
        )

    /** Each copy of a repeat has its own conditions, so a limit for each expression would be no limit. */
    @Test
    fun `all expressions of a load share the steps`() =
        runTest {
            val env = customVariable(ENV, optionsOf("a".repeat(40)))
            val panels =
                mapOf("before" to "^x", "slow" to """^(a|aa)+\1b$""", "after" to "^x").map { (key, pattern) ->
                    val conditions = Conditions(listOf(matches(pattern)), isEachNeeded = true, isShownWhenMet = true)
                    panel(key).copy(conditions = conditions)
                }

            val resolved = EngineBench(this).resolve(dashboard(rowOf(*panels.toTypedArray()), variables = listOf(env)))

            val visible = resolved.rows.flatMap { it.panels }.map { it.key.value }
            assertEquals("Without steps, no expression hides a panel", listOf("slow", "after"), visible)
        }

    @Test
    fun `each value of a list counts`() =
        deciding(
            isValue("a") to true,
            isValue("c") to false,
            Condition.OnVariable(ENV, Comparison.NOT_EQUALS, "a") to false,
            Condition.OnVariable(ENV, Comparison.NOT_EQUALS, "c") to true,
            matches("^b") to true,
            Condition.OnVariable(ENV, Comparison.NOT_MATCHES, "^b") to false,
            value = chosen("a", "b"),
        )

    @Test
    fun `the word All means that everything is selected`() =
        deciding(
            isValue("all") to true,
            Condition.OnVariable(ENV, Comparison.NOT_EQUALS, "ALL") to false,
            isValue("a") to true,
            matches("^All$") to false,
            value = VariableValue.All,
        )

    @Test
    fun `an unknown variable and an interval that is not valid decide nothing`() =
        deciding(
            Condition.OnVariable("gone", Comparison.EQUALS, "a") to true,
            Condition.OnTimeRange("soon") to true,
            value = chosen("a"),
        )

    @Test
    fun `the length of the time range decides`() =
        deciding(
            Condition.OnTimeRange("6h") to true,
            Condition.OnTimeRange("1h") to false,
            value = chosen("a"),
            window = TimeWindow(from = "now-6h", to = "now"),
        )

    @Test
    fun `a group needs all or one of its conditions, and shows or hides`() =
        deciding(
            Conditions(listOf(isValue("a"), isValue("c")), isEachNeeded = true, isShownWhenMet = true) to false,
            Conditions(listOf(isValue("a"), isValue("c")), isEachNeeded = false, isShownWhenMet = true) to true,
            Conditions(listOf(isValue("a"), isValue("c")), isEachNeeded = false, isShownWhenMet = false) to false,
            Conditions(listOf(isValue("a"), isValue("c")), isEachNeeded = true, isShownWhenMet = false) to true,
            value = chosen("a"),
        )

    @Test
    fun `each copy decides with its own value, also about the rows in it`() =
        runTest {
            val job =
                customVariable(
                    name = "job",
                    options = optionsOf("app", "node"),
                    choice = MULTI_WITH_ALL,
                    saved = VariableValue.All,
                )
            val shown =
                Conditions(
                    listOf(Condition.OnVariable("job", Comparison.EQUALS, "app")),
                    isEachNeeded = true,
                    isShownWhenMet = true,
                )
            val row = rowOf(repeat = "job", title = "\$job").copy(key = SectionKey("row"), conditions = shown)
            val inner = rowOf(panel("1")).copy(key = SectionKey("inner"), parent = SectionKey("row"))
            val repeated = rowOf(panel("2", title = "\$job", repeat = "job").copy(conditions = shown))

            val resolved = EngineBench(this).resolve(dashboard(row, inner, repeated, variables = listOf(job)))

            assertEquals(listOf("app", null, null), resolved.rows.map { it.title })
            assertEquals(
                listOf("app"),
                resolved.rows
                    .last()
                    .panels
                    .map { it.title },
            )
        }

    @Test
    fun `the data of a panel decides after its first answer`() =
        runTest {
            val full = Condition.OnData(isExpected = true)
            val empty = Condition.OnData(isExpected = false)
            val states = listOf(null, PanelState.Loading, ready(result(1.0)), ready(NOTHING), FAILED)

            assertEquals(
                listOf(true, true, true, false, false),
                states.map {
                    panelWith(Conditions(listOf(full), isEachNeeded = true, isShownWhenMet = true)).isVisibleWith(it)
                },
            )
            assertEquals(
                listOf(true, true, false, true, true),
                states.map {
                    panelWith(Conditions(listOf(empty), isEachNeeded = true, isShownWhenMet = true)).isVisibleWith(it)
                },
            )
            assertEquals(
                listOf(true, true, true, false, false),
                states.map {
                    panelWith(Conditions(listOf(empty), isEachNeeded = true, isShownWhenMet = false)).isVisibleWith(it)
                },
            )
        }

    @Test
    fun `another condition can decide before the data`() =
        runTest {
            val data = Condition.OnData(isExpected = true)
            val any = panelWith(Conditions(listOf(data, isValue("a")), isEachNeeded = false, isShownWhenMet = true))
            val both = panelWith(Conditions(listOf(data, isValue("a")), isEachNeeded = true, isShownWhenMet = true))
            val none = panelWith(Conditions(listOf(data, isValue("b")), isEachNeeded = true, isShownWhenMet = true))

            assertEquals(true, resolved(EngineBench(this), any)?.isVisibleWith(ready(NOTHING)))
            assertEquals(false, resolved(EngineBench(this), both)?.isVisibleWith(ready(NOTHING)))
            assertEquals(null, resolved(EngineBench(this), none))
        }

    private fun matches(pattern: String) = Condition.OnVariable(ENV, Comparison.MATCHES, pattern)

    private fun isValue(value: String) = Condition.OnVariable(ENV, Comparison.EQUALS, value)

    private fun panelWith(conditions: Conditions) = panel("1").copy(conditions = conditions)

    private fun ready(data: PanelData) =
        PanelState.Ready(data = data, range = periodOf(start = START, end = START.plusSeconds(1)), readAt = START)

    private suspend fun resolved(
        bench: EngineBench,
        panel: Panel,
    ): Panel? {
        val env = customVariable(ENV, optionsOf("a", "b"))
        return bench
            .resolve(dashboard(rowOf(panel), variables = listOf(env)))
            .rows
            .single()
            .panels
            .singleOrNull()
    }

    private fun deciding(
        vararg cases: Pair<Any, Boolean>,
        value: VariableValue,
        window: TimeWindow = LAST_HOUR,
    ): TestResult =
        runTest {
            val env = customVariable(ENV, optionsOf("a", "b", "prod", "PROD"), MULTI_WITH_ALL)
            cases.forEach { (case, isVisible) ->
                val conditions =
                    case as? Conditions
                        ?: Conditions(listOf(case as Condition), isEachNeeded = true, isShownWhenMet = true)
                val row = rowOf(panel("1")).copy(conditions = conditions)

                val resolved =
                    EngineBench(this).resolve(
                        dashboard(row, variables = listOf(env)),
                        selecting(ENV to value),
                        window = window,
                    )

                assertEquals("$case", isVisible, resolved.rows.isNotEmpty())
            }
        }

    private companion object {
        const val ENV = "env"
        val NOTHING = PanelData(frames = emptyList(), errors = emptyMap())
        val FAILED = PanelState.Failed(StackError.Unreachable)
    }
}
