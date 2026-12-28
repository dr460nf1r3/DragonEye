package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter.Operator
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.variables.MULTI
import org.dr460nf1r3.dragoneye.core.dashboard.variables.MULTI_WITH_ALL
import org.dr460nf1r3.dragoneye.core.dashboard.variables.SINGLE
import org.dr460nf1r3.dragoneye.core.dashboard.variables.customVariable
import org.dr460nf1r3.dragoneye.core.dashboard.variables.optionsOf
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Ported from `packages/scenes/src/variables/interpolation/sceneInterpolator.test.ts` of Grafana Scenes 9.3.0
 * (Apache-2.0).
 */
class SceneInterpolatorTest {
    private val people =
        listOf(
            VariableOption(
                text = "Clementina DuBuque",
                value = "10",
                fields = mapOf("username" to "Moriah.Stanton", "address.city" to "Bonn"),
            ),
            VariableOption(
                text = "Leanne Graham",
                value = "11",
                fields = mapOf("username" to "Bret"),
            ),
        )

    @Test
    fun `the custom value for All can use another variable`() {
        val test = all(allValue = "\$other|\$test")
        val other = resolved("other", SINGLE, optionsOf("a.b\"c"))

        assertEquals("a.b\"c|\$test", Interpolation(listOf(test, other), Globals(emptyMap())).plain("\${test}"))
        assertEquals("a.b\\\"c|\$test", Interpolation(listOf(test, other), Globals(emptyMap())).expression("\$test"))
        assertEquals("%24other%7C%24test", using(test).plain("\${test:percentencode}"))
    }

    @Test
    fun `reads a field of the option`() {
        val one =
            using(
                resolved(
                    name = "user",
                    choice = SINGLE,
                    options = people,
                    chosen = people.take(1),
                ),
            )
        val two = using(resolved("user", MULTI, people))

        assertEquals("Moriah.Stanton", one.plain("\${user.username}"))
        assertEquals("Bonn Bonn", one.plain("\${user.address.city} \${user[\"address\"].city}"))
        assertEquals("Moriah.Stanton", one.plain("\${user.username:text}"))
        assertEquals("Moriah.Stanton + Bret", two.plain("\${user.username:text}"))
        assertEquals("{Moriah.Stanton,Bret}", two.plain("\${user.username}"))
        assertEquals("", one.plain("\${user.nothing}"))
    }

    @Test
    fun `a value without an option has no fields`() {
        val typed =
            resolved(
                name = "user",
                choice = SINGLE,
                options = people,
                chosen = optionsOf("99"),
            )

        assertEquals("99", using(typed).plain("\${user.username}"))
    }

    @Test
    fun `reads one value of a list by its number`() {
        val interpolation = using(resolved("test", MULTI, optionsOf("hello", "world")))

        assertEquals("test.{hello,world}.asd", interpolation.plain("test.\${test}.asd"))
        assertEquals("test.world.asd", interpolation.plain("test.\${test.1}.asd"))
        assertEquals("Leanne Graham", using(resolved("user", MULTI, people)).plain("\${user.1:text}"))
    }

    @Test
    fun `gives the value or the values of the filter on a label`() {
        val interpolation = using(filters(env("prod"), region("us")))

        assertEquals("prod us", interpolation.plain("\${filters[\"env\"]} \${filters['region']}"))
        assertEquals("=", interpolation.plain("\${filters[\"env\"].operator}"))
        assertEquals("<><>", interpolation.plain($$"""<${filters["zone"]}><${filters["zone"]:csv}>"""))
    }

    @Test
    fun `formats the values of a filter with many values`() {
        val interpolation = using(filters(LabelFilter("env", Operator.ONE_OF, listOf("prod", "staging"))))
        val expected =
            mapOf(
                ":csv" to "prod,staging",
                ":json" to """["prod","staging"]""",
                ":pipe" to "prod|staging",
                ":singlequote" to "'prod','staging'",
                "" to "{prod,staging}",
            )

        assertEquals(expected, expected.mapValues { (format, _) -> interpolation.plain("\${filters[\"env\"]$format}") })
        assertEquals("=|", interpolation.plain("\${filters[\"env\"].operator}"))
    }

    /** The cases are from "getValue per-key resolution" in `AdHocFiltersVariable.test.tsx`. */
    @Test
    fun `a filter that limits nothing gives no value`() {
        val all = LabelFilter("env", Operator.ONE_OF, listOf("\$__all"))
        val expected =
            mapOf(
                $$"""${filters["env"]:text}""" to "All",
                $$"""${filters["env"]:regex}""" to "",
                $$"""${filters["env"]:raw}""" to "",
                $$"""${filters["env"]}""" to "",
                $$"""env=~"${filters["env"]}"""" to """env=~""""",
                $$"""x=1&${filters["env"]:queryparam}""" to "x=1&",
            )

        listOf(all, LabelFilter("env", Operator.MATCHES, listOf(".*"))).forEach { filter ->
            val interpolation = using(filters(filter))
            assertEquals(expected, expected.mapValues { (text, _) -> interpolation.expression(text) })
            assertEquals(filter.operator.sign, interpolation.plain("\${filters[\"env\"].operator}"))
            val both = using(filters(filter, env("prod")))
            assertEquals("prod =", both.plain($$"""${filters["env"]} ${filters["env"].operator}"""))
        }
        assertEquals("All", using(filters(env("All"))).plain($$"""${filters["env"]:regex}"""))
        assertEquals("", using(filters(env("prod"))).plain($$"""${filters["env"].foo}${filters["zone"].operator}"""))
    }

    /** The case "flattens multiple filters sharing a key" of the same file. */
    @Test
    fun `all filters on one label give their values together`() {
        val several = LabelFilter("env", Operator.ONE_OF, listOf("test", "dev"))
        val interpolation = using(filters(env("prod"), region("us"), env("staging"), several))

        assertEquals("prod,staging,test,dev", interpolation.plain($$"""${filters["env"]:csv}"""))
        assertEquals("(prod|staging|test|dev)", interpolation.expression($$"""${filters["env"]}"""))
        val one = using(filters(LabelFilter("env", Operator.ONE_OF, listOf("a.b"))))
        assertEquals("a.b", one.expression($$"""${filters["env"]}"""))
    }

    @Test
    fun `gives all filters as the data source writes them`() {
        val interpolation = using(filters(env("prod"), region("us")))

        listOf("\$filters", "\${filters}", "\${filters.env}", "\${filters:csv}").forEach { text ->
            assertEquals(text, FILTER_TEXT, interpolation.expression(text))
        }
        assertEquals(FILTER_TEXT, interpolation.label("\$filters"))
        assertEquals(
            "var-filters=env%7C%3D%7Cprod&var-filters=region%7C%3D%7Cus",
            interpolation.variables.addressQuery(room = MOST_SIGNS),
        )
    }

    /** Only a query of the data source can have the signs of the filters without a change. */
    @Test
    fun `the format of a reference also counts for all filters`() {
        val text = """env="<a href=x>'b'""""
        val interpolation = using(filters(env("x")).copy(expression = text))
        val expected =
            mapOf(
                "html" to "env=&quot;&lt;a href=x&gt;&#39;b&#39;&quot;",
                "regex" to """env="<a href=x>'b'"""",
                "singlequote" to """'env="<a href=x>\'b\'"'""",
                "uriencode" to "env=%22%3Ca%20href=x%3E%27b%27%22",
                "percentencode" to "env%3D%22%3Ca%20href%3Dx%3E%27b%27%22",
                "raw" to text,
            )

        assertEquals(expected, expected.mapValues { (format, _) -> interpolation.plain("\${filters:$format}") })
        assertEquals(
            listOf(text, text),
            listOf(false, true).map { interpolation.expression("\$filters", isLogQl = it) },
        )
    }

    /** The value of a filter comes from the user or from a link, and not from the author of the dashboard. */
    @Test
    fun `a reference in the value of a filter stays`() {
        val secret = resolved("secret", SINGLE, optionsOf("x"))
        val filters = filters(env("\$secret")).copy(expression = "env=\"\$secret\"")

        val interpolation = Interpolation(listOf(secret, filters), Globals(emptyMap()))

        assertEquals("env=\"\$secret\"", interpolation.expression("\$filters"))
    }

    @Test
    fun `leaves a name that every object of JavaScript has`() {
        assertEquals("\$toString = 1", using(all(null)).plain("\$toString = 1"))
    }

    private fun env(value: String) = LabelFilter("env", Operator.EQUAL, listOf(value))

    private fun region(value: String) = LabelFilter("region", Operator.EQUAL, listOf(value))

    private fun filters(vararg filters: LabelFilter): ResolvedVariable =
        ResolvedVariable(
            variable =
                Variable.Filters(
                    name = "filters",
                    label = null,
                    isHidden = false,
                    saved = null,
                    sourceUid = "prom",
                ),
            options = emptyList(),
            value = VariableValue.Filtered(filters.toList()),
            expression = FILTER_TEXT,
        )

    private fun all(allValue: String?) =
        ResolvedVariable(
            customVariable("test", optionsOf("a"), MULTI_WITH_ALL.copy(allValue = allValue)),
            optionsOf("a"),
            VariableValue.All,
        )

    private fun resolved(
        name: String,
        choice: Variable.Choice,
        options: List<VariableOption>,
        chosen: List<VariableOption> = options,
    ) = ResolvedVariable(customVariable(name, options, choice), options, VariableValue.Chosen(chosen))

    private fun using(variable: ResolvedVariable) = Interpolation(listOf(variable), Globals(emptyMap()))

    private companion object {
        const val FILTER_TEXT = """env="prod",region="us""""
    }
}
