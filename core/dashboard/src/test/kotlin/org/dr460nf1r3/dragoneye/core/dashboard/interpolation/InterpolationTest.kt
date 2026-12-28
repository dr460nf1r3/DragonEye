package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import org.dr460nf1r3.dragoneye.core.dashboard.START
import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.selecting
import org.dr460nf1r3.dragoneye.core.dashboard.variables.MULTI
import org.dr460nf1r3.dragoneye.core.dashboard.variables.MULTI_WITH_ALL
import org.dr460nf1r3.dragoneye.core.dashboard.variables.SINGLE
import org.dr460nf1r3.dragoneye.core.dashboard.variables.customVariable
import org.dr460nf1r3.dragoneye.core.dashboard.variables.optionsOf
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneOffset

class InterpolationTest {
    private val globals =
        Globals(mapOf("__from" to "1766750400000", "__dashboard" to "Node", "__dashboard.uid" to "node"))

    @Test
    fun `replaces each form of a reference`() {
        val text = "\$job \${job} [[job]] \${job:raw} [[job:raw]] a\${job}b"

        assertEquals("node node node node node anodeb", using(single("node")).expression(text))
    }

    /** JavaScript only has the letters and digits of ASCII in a name, so Grafana ends the name there. */
    @Test
    fun `another letter ends the name of a reference`() {
        assertEquals("nodeé node\u0663", using(single("node")).expression("\$jobé \$job\u0663"))
        assertEquals("[[jobé]] \${job\u0663}", using(single("node")).expression("[[jobé]] \${job\u0663}"))
    }

    @Test
    fun `leaves an unknown name and the macros of the data source`() {
        val text = "rate(up[\$__rate_interval])[\${__range}:\$__interval] \$jobs \${jobs.path} \$1 [[nothing]] \$"

        assertEquals(text, using(single("node")).expression(text))
    }

    @Test
    fun `does not replace a reference inside a value`() {
        assertEquals("\$job", using(single("\$job")).plain("\$job"))
    }

    @Test
    fun `escapes a value for the string of a Prometheus expression`() {
        assertEquals("""a.b\\c\"d""", using(single("""a.b\c"d""")).expression("\$job"))
    }

    /** Grafana leaves these signs, and each of them can end a string of a query. */
    @Test
    fun `no value ends the string of a Prometheus expression`() {
        val text = $$"""{a="$job", b='$job', c=`$job`} # $job's `$job`"""

        assertEquals(
            """{a="\x27\x60\n\r", b='\x27\x60\n\r', c=`'\x60""" + "\n\r`} # " + """\x27\x60\n\r's `\x27\x60\n\r`""",
            using(single("'`\n\r")).expression(text),
        )
        assertEquals("""(\\\x27|\x60|\n)""", using(multi("'", "`", "\n")).expression("\$job"))
    }

    /** PromQL refuses `\"` there, and `\'` between double quotes. */
    @Test
    fun `a quote gets a code between single quotes`() {
        val text = $$"""a{b='$job', c="$job"}"""

        assertEquals("""a{b='\\\x22', c="\\\""}""", using(single("""\"""")).expression(text))
        assertEquals("""'\\\x22\\.'""", using(multi("\".")).expression($$"'$job'"))
    }

    @Test
    fun `escapes the values of a variable with many choices for a regular expression in a string`() {
        assertEquals("""a\\.b:9""", using(multi("a.b:9")).expression("\$job"))
        assertEquals("""(a\\.b|c\\+)""", using(multi("a.b", "c+")).expression("\$job"))
        assertEquals("""C:\\\\x\\\"y""", using(multi("""C:\x"y""")).expression("\$job"))
    }

    /** An address with an empty part between two signs is not the one that Grafana writes. */
    @Test
    fun `a list without a value stays in an address`() {
        assertEquals("a=1&var-job=&b=2", using(multi()).plain("a=1&\${job:queryparam}&b=2"))
    }

    @Test
    fun `formats two values`() {
        val interpolation = using(multi("a.b", "c'd"))
        val expected =
            mapOf(
                "regex" to """(a\.b|c'd)""",
                "pipe" to "a.b|c'd",
                "csv" to "a.b,c'd",
                "raw" to "a.b,c'd",
                "singlequote" to """'a.b','c\'d'""",
                "doublequote" to """"a.b","c'd"""",
                "json" to """["a.b","c'd"]""",
                "glob" to "{a.b,c'd}",
                "text" to "a.b + c'd",
                "queryparam" to "var-job=a.b&var-job=c%27d",
                "percentencode" to "%7Ba.b%2Cc%27d%7D",
                "unknown" to "{a.b,c'd}",
            )

        assertEquals(expected, expected.mapValues { (format, _) -> interpolation.expression("\${job:$format}") })
    }

    @Test
    fun `formats one value without the signs of a list`() {
        val interpolation = using(single("a b~*"))
        val expected =
            mapOf(
                "regex" to """a b~\*""",
                "csv" to "a b~*",
                "json" to "a b~*",
                "glob" to "a b~*",
                "singlequote" to "'a b~*'",
                "percentencode" to "a%20b~%2A",
            )

        assertEquals(expected, expected.mapValues { (format, _) -> interpolation.expression("\${job:$format}") })
    }

    /** Grafana leaves the backslash and the line ends, so an option of the server could end its string. */
    @Test
    fun `a format with quotes makes a complete string`() {
        val value = """a\'"""" + "\n\r"

        assertEquals("""'a\\\'"\n\r'""", using(single(value)).expression($$"${job:singlequote}"))
        assertEquals(""""a\\'\"\n\r"""", using(single(value)).expression($$"${job:doublequote}"))
    }

    @Test
    fun `gives all options for All`() {
        val interpolation = using(all(allValue = null))

        assertEquals("""(a\\.b|c)""", interpolation.expression("\$job"))
        assertEquals("All", interpolation.label("\$job"))
        assertEquals("var-job=%24__all", interpolation.plain("\${job:queryparam}"))
    }

    @Test
    fun `gives the value for All of the dashboard without escaping it`() {
        val interpolation = using(all(allValue = "a.+"))

        assertEquals("a.+", interpolation.expression("\$job"))
        assertEquals("a.+", interpolation.expression("\${job:regex}"))
        assertEquals("All", interpolation.expression("\${job:text}"))
    }

    @Test
    fun `shows the text of an option in a title and its value elsewhere`() {
        val option = VariableOption(text = "Production", value = "prod")
        val variable = customVariable("job", listOf(option))
        val interpolation = using(ResolvedVariable(variable, listOf(option), VariableValue.Chosen(listOf(option))))

        assertEquals("Production", interpolation.label("\$job"))
        assertEquals("prod", interpolation.plain("\$job"))
    }

    @Test
    fun `the scope of a repeat wins over the value of the dashboard`() {
        val interpolation = Interpolation(listOf(multi("a", "b")), globals, selecting("job" to chosen("b")))

        assertEquals("b", interpolation.expression("\$job"))
    }

    @Test
    fun `uses the first data source of a list`() {
        assertEquals("a", using(multi("a", "b")).source("\${job}"))
        assertEquals("prom", using(multi("a", "b")).source("prom"))
    }

    @Test
    fun `an automatic interval has the length that its variable calculated`() {
        val auto = chosen("\$__auto")
        val step =
            Variable.Interval(name = "step", label = null, isHidden = false, saved = auto, options = auto.options)

        assertEquals(
            "rate(up[2m])",
            Interpolation(
                listOf(ResolvedVariable(step, auto.options, auto)),
                Globals
                    .forDashboard(
                        dashboard(),
                        range = TimeRange(start = START, end = START.plusSeconds(3_600)),
                        zone = ZoneOffset.UTC,
                    ),
            ).expression("rate(up[\$step])"),
        )
    }

    @Test
    fun `replaces the globals of the dashboard`() {
        val text = "\$__from \${__from:date} \${__from:date:seconds} \$__dashboard \${__dashboard.uid}"

        assertEquals(
            "1766750400000 2025-12-26T12:00:00.000Z 1766750400 Node node",
            using(single("node")).expression(text),
        )
    }

    private fun using(variable: ResolvedVariable) = Interpolation(listOf(variable), globals)

    private fun single(value: String) = resolved(SINGLE, value)

    private fun multi(vararg values: String) = resolved(MULTI, *values)

    private fun resolved(
        choice: Variable.Choice,
        vararg values: String,
    ) = ResolvedVariable(customVariable("job", optionsOf(*values), choice), optionsOf(*values), chosen(*values))

    private fun all(allValue: String?): ResolvedVariable {
        val options = optionsOf("a.b", "c")
        return ResolvedVariable(
            customVariable("job", options, MULTI_WITH_ALL.copy(allValue = allValue)),
            options,
            VariableValue.All,
        )
    }
}
