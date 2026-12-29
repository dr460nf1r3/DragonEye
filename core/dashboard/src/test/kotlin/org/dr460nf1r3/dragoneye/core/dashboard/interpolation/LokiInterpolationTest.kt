package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.variables.MULTI
import org.dr460nf1r3.dragoneye.core.dashboard.variables.MULTI_WITH_ALL
import org.dr460nf1r3.dragoneye.core.dashboard.variables.SINGLE
import org.dr460nf1r3.dragoneye.core.dashboard.variables.customVariable
import org.dr460nf1r3.dragoneye.core.dashboard.variables.optionsOf
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The first three tests are ported from src/datasource.test.ts of the Loki plugin 13.2.5 of Grafana (AGPL-3.0-only).
 */
class LokiInterpolationTest {
    /**
     * The test of the plugin wants each value without a change. Section 16 of `docs/specs/variables.md` decides against
     * it: a value must not end the string around it, so these signs get an escape for one value too.
     */
    @Test
    fun `escapes in a variable with one value only the signs that can end a string`() {
        val expected =
            mapOf(
                """abc'$^*{}[]+?.()|""" to """abc\x27$^*{}[]+?.()|""",
                """a\\bc"d""" to """a\\\\bc\"d""",
                "hello world" to "hello world",
                "a`b\nc" to """a\x60b\nc""",
            )

        assertEquals(expected, expected.mapValues { (value, _) -> resolve(SINGLE, value) })
        assertEquals("""|= "a.b" |~ "a.b"""", resolve(SINGLE, "a.b", text = $$"""|= "$job" |~ "$job""""))
    }

    /** A raw string has no escapes, so a regular expression of the user stays as it is. */
    @Test
    fun `a value between backticks only loses its backticks`() {
        val text = $$"""{a="$job"} |~ `$job` | b="$job""""

        assertEquals("""{a="\\d\"\x60"} |~ `\d"\x60` | b="\\d\"\x60"""", resolve(SINGLE, "\\d\"`", text = text))
        assertEquals("""|~ `a\\.b"|c\x60`""", resolve(MULTI, "a.b\"", "c`", text = "|~ `\$job`"))
    }

    /** The first value is the one that a review of the app found. */
    @Test
    fun `no value ends its string`() {
        val values = listOf("""x", foo="""", "a'b", "`", "\n", "\\")

        assertEquals(
            """{job=~"x\", foo=\"|a\x27b|\x60|\n|\\\\"}""",
            resolve(MULTI, *values.toTypedArray(), text = $$"""{job=~"$job"}"""),
        )
    }

    @Test
    fun `escapes one value of a variable with several values`() {
        listOf(MULTI, ALL_ONLY).forEach { choice ->
            assertEquals("""looking\\*glass""", resolve(choice, "looking*glass"))
            assertEquals("""\\$\\^\\*\\{\\}\\[\\]\\+\\?\\.\\(\\)\\|""", resolve(choice, "$^*{}[]+?.()|"))
            assertEquals("""a\\\\b""", resolve(choice, """a\b"""))
        }
    }

    /** A matcher always compares the whole value, so Grafana writes no parentheses. */
    @Test
    fun `puts several values together without parentheses`() {
        assertEquals("""a\\|bc|de\\|f""", resolve(MULTI, "a|bc", "de|f"))
        assertEquals("""a\\|bc|de\\|f""", resolve(MULTI_WITH_ALL, "a|bc", "de|f"))
    }

    @Test
    fun `gives all values or the text that the dashboard has for them`() {
        val all = VariableValue.All

        assertEquals("""a\\.b|c""", resolved(MULTI_WITH_ALL, all).expression("\$job", isLogQl = true))
        assertEquals(".+", resolved(MULTI_WITH_ALL.copy(allValue = ".+"), all).expression("\$job", isLogQl = true))
    }

    @Test
    fun `leaves the macros that Loki replaces`() {
        val text = $$"""rate({job="node"}[$__auto]) or [$__interval] or [$__range]"""

        assertEquals(text, resolve(SINGLE, "node", text = text))
    }

    @Test
    fun `a dashboard cannot name the format of the data source`() {
        assertEquals("{a.b,c}", resolve(MULTI, "a.b", "c", text = "\${job:loki}"))
    }

    private fun resolve(
        choice: Variable.Choice,
        vararg values: String,
        text: String = "\$job",
    ) = resolved(choice, chosen(*values)).expression(text, isLogQl = true)

    private fun resolved(
        choice: Variable.Choice,
        value: VariableValue,
    ): Interpolation {
        val variable = customVariable("job", optionsOf("a.b", "c"), choice)
        return Interpolation(listOf(ResolvedVariable(variable, variable.options, value)), Globals(emptyMap()))
    }

    private companion object {
        val ALL_ONLY = MULTI_WITH_ALL.copy(isMulti = false)
    }
}
