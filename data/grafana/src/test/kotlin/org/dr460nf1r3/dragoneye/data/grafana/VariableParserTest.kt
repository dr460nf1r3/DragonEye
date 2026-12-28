package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable.Sort.Order
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VariableParserTest {
    private val parser = VariableParser(Fixtures.names)
    private val recorded =
        json(recorded("dashboard-panels")).group("dashboard").group("templating").groups("list").associate {
            it.text("name") to parser.parse(it)
        }

    @Test
    fun `reads the steps of an interval as Grafana does`() {
        val steps =
            listOf("1m 5m;10m", """"2 h",'1d'""", "", "1m\u06632m")
                .map { parse(intervalOf(it)).cast<Variable.Interval>().options }
                .map { options -> options.map { it.value } }

        assertEquals(listOf(listOf("1m", "5m", "10m"), listOf("2 h", "1d"), emptyList(), listOf("1m", "2m")), steps)
        val withoutQuery = parse("""{"type": "interval", "name": "a"}""").cast<Variable.Interval>()
        assertEquals("1m,10m,30m,1h,6h,12h,1d,7d,14d,30d", withoutQuery.options.joinToString(",") { it.value })
    }

    @Test
    fun `reads a query variable`() {
        val expected =
            Variable.Query(
                name = "job",
                label = "Job",
                isHidden = false,
                saved = VariableValue.All,
                sourceUid = "\${source}",
                query = "label_values(up, job)",
                regex = null,
                sort = Variable.Sort(Order.ALPHABETICAL, isDescending = false),
                hasTimeRefresh = false,
                choice = Variable.Choice(isMulti = true, hasAll = true, allValue = ".+"),
            )
        val instance = recorded["instance"].cast<Variable.Query>()

        assertEquals(expected, recorded["job"])
        assertEquals("/.*:9.*/", instance.regex)
        assertEquals(Variable.Sort(Order.NUMERICAL, isDescending = false), instance.sort)
        assertTrue(instance.hasTimeRefresh)
        assertEquals(Variable.Choice(isMulti = false, hasAll = true, allValue = null), instance.choice)
        assertEquals(VariableValue.All, instance.saved)
    }

    @Test
    fun `reads the variables without a query`() {
        val step = recorded["step"].cast<Variable.Interval>()

        assertEquals(listOf("30s", "1m", "5m"), step.options.map { it.value })
        assertEquals(chosen("1m"), step.saved)
        assertEquals(
            Variable.Constant(name = "env", label = null, isHidden = true, saved = chosen("test")),
            recorded["env"],
        )
        assertEquals("prometheus", recorded["source"].cast<Variable.DataSource>().sourceType)
        assertEquals(
            Variable.Textbox(name = "note", label = null, isHidden = false, saved = chosen("free text")),
            recorded["note"],
        )
    }

    @Test
    fun `reads the options of a custom variable from its text`() {
        val csv = custom("""{"type": "custom", "name": "a", "options": [], "query": "One : 1, two,a\\,b, http://x"}""")
        val json =
            custom(
                """
                {"type": "custom", "name": "a", "valuesFormat": "json",
                                "query": "[{\"text\": \"One\", \"value\": 1}, {\"value\": \"two\"}]"}
                """.trimIndent(),
            )

        val options =
            listOf("One" to "1", "two" to "two", "a,b" to "a,b", "http://x" to "http://x").map { (text, value) ->
                option(text, value = value)
            }
        assertEquals(options, csv.options)
        assertEquals(options.take(2), json.options)
        assertTrue(
            custom("""{"type": "custom", "name": "a", "valuesFormat": "json", "query": "["}""").options.isEmpty(),
        )
    }

    @Test
    fun `reads the options of an automatic interval`() {
        val variable = intervalWith($$""""auto": true, "auto_count": 100, "auto_min": "1m"""")

        assertEquals(Variable.Interval.Automatic(steps = 100, minimum = "1m"), variable.automatic)
        assertEquals(listOf(option("1m"), option("5m")), variable.options)
        val default = Variable.Interval.Automatic(steps = 30, minimum = "10s")
        assertEquals(default, intervalWith(""""auto": true, "auto_count": 0""").automatic)
        assertNull(intervalWith(""""auto": false""").automatic)
    }

    @Test
    fun `a text variable without a current value has its default text`() {
        val variable = parse("""{"type": "textbox", "name": "a", "query": "default", "current": {}}""")

        assertEquals(chosen("default"), variable.cast<Variable.Textbox>().saved)
    }

    @Test
    fun `reads the saved value in each form`() {
        assertNull(saved("{}"))
        assertNull(saved("""{"text": "", "value": ""}"""))
        assertNull(saved("""{"text": [], "value": []}"""))
        assertEquals(VariableValue.All, saved($$"""{"text": "All", "value": "$__all"}"""))
        assertEquals(chosen("5"), saved("""{"text": 5, "value": 5}"""))
        assertEquals(chosen("a", "b"), saved("""{"text": "a + b", "value": ["a", "b"]}"""))
        assertEquals(
            VariableValue.Chosen(listOf(option("One", value = "1"), option("Two", value = "2"))),
            saved("""{"text": ["One", "Two"], "value": ["1", "2"]}"""),
        )
    }

    @Test
    fun `a saved data source has its ID and not its name`() {
        val variable =
            parse(
                """
                {"type": "datasource", "name": "ds", "query": "loki",
                                "current": {"text": "Logs", "value": "Logs"}}
                """.trimIndent(),
            )

        assertEquals(VariableValue.Chosen(listOf(option("Logs", value = "loki"))), variable?.saved)
    }

    @Test
    fun `reads the sort order`() {
        val sorts =
            (0..9).map {
                parse("""{"type": "query", "name": "a", "query": "x", "sort": $it}""").cast<Variable.Query>().sort
            }

        val orders = listOf(Order.ALPHABETICAL, Order.NUMERICAL, Order.ALPHABETICAL_IGNORE_CASE, Order.NATURAL)
        val expected =
            orders.flatMap { listOf(Variable.Sort(it, isDescending = false), Variable.Sort(it, isDescending = true)) }
        val unsorted = Variable.Sort(Order.NONE, isDescending = false)
        assertEquals(listOf(unsorted) + expected + unsorted, sorts)
    }

    @Test
    fun `a query in the format of another data source is not supported`() {
        val variable = parse("""{"type": "query", "name": "a", "query": {"stream": "x"}}""")

        assertEquals("query", variable.cast<Variable.Unsupported>().typeName)
        assertNull(parse("""{"type": "custom"}"""))
    }

    private fun intervalWith(options: String) =
        parse("""{"type": "interval", "name": "iv", "query": "1m,5m", $options}""").cast<Variable.Interval>()

    private fun intervalOf(query: String) =
        JsonObject(mapOf("type" to "interval", "name" to "a", "query" to query).mapValues { JsonPrimitive(it.value) })
            .toString()

    private fun parse(variable: String) = parser.parse(json(variable))

    private fun custom(variable: String) = parse(variable).cast<Variable.Custom>()

    private fun saved(current: String) = parse("""{"type": "custom", "name": "a", "current": $current}""")?.saved

    private fun chosen(vararg values: String) = VariableValue.Chosen(values.map { option(it) })

    private fun option(
        text: String,
        value: String = text,
    ) = VariableOption(text = text, value = value)
}
