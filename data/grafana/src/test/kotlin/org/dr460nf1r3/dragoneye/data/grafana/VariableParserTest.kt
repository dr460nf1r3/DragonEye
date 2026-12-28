package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter.Operator
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable.Sort.Order
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableTraits
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable.FixedOptions.Place as FixedPlace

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
        assertEquals(options.take(2), json.options.map { it.copy(fields = emptyMap()) })
        assertTrue(
            custom("""{"type": "custom", "name": "a", "valuesFormat": "json", "query": "["}""").options.isEmpty(),
        )
    }

    /** A repeat of a regular expression must not need a part of the stack for each sign. */
    @Test
    fun `reads a very long option`() {
        val long = "x".repeat(100_000)

        val options = custom("""{"type": "custom", "name": "a", "query": "$long\\,$long,b"}""").options

        assertEquals(listOf("$long,$long", "b"), options.map { it.value })
    }

    /** A backslash is only an escape directly before a comma. */
    @Test
    fun `reads an option with many backslashes`() {
        val many = """\a""".repeat(100_000)
        val texts = custom(JsonPrimitive("""$many,x\\,y\,,,\""")).map { it.value }

        assertEquals(listOf(many, """x\,y,""", """\"""), texts)
    }

    private fun custom(query: JsonPrimitive): List<VariableOption> =
        custom("""{"type": "custom", "name": "a", "query": $query}""").options

    @Test
    fun `an option in JSON has all its fields`() {
        val query = """[{"value": "b", "mail": {"to": "b@x"}, "floor.no": 3, "tags": ["t", null], "gone": null}]"""
        val variable = """{"type": "custom", "name": "a", "valuesFormat": "json", "query": ${JsonPrimitive(query)}}"""

        val fields = mapOf("value" to "b", "mail.to" to "b@x", "floor.no" to "3", "tags.0" to "t")
        assertEquals(listOf(VariableOption("b", value = "b", fields = fields)), custom(variable).options)
    }

    @Test
    fun `an interval without a text has the steps of its options`() {
        val variable = parse("""{"type": "interval", "name": "a", "options": [{"value": "1m"}, {"value": "5m"}]}""")

        assertEquals(listOf(option("1m"), option("5m")), variable.cast<Variable.Interval>().options)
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
    fun `reads the parts of a query that is not only a text`() {
        val loki = """{"type": 1, "label": "job", "stream": {"name": "x"}, "refId": "A"}"""
        val variable = parse("""{"type": "query", "name": "a", "query": $loki}""").cast<Variable.Query>()

        assertEquals("", variable.query)
        assertEquals(mapOf("type" to "1", "label" to "job", "stream.name" to "x"), variable.queryFields)
        assertNull(parse("""{"type": "custom"}"""))
    }

    @Test
    fun `reads what all types have besides the value`() {
        val options = """"description": "Why", "hide": 1, "skipUrlSync": true, "allowCustomValue": false"""
        val expected =
            VariableTraits(
                description = "Why",
                place = VariableTraits.Place.CHIP_WITHOUT_LABEL,
                isInLinks = false,
                hasFreeInput = false,
            )
        val types = listOf("query", "custom", "constant", "textbox", "interval", "datasource", "switch", "adhoc", "new")

        assertEquals(
            types.associateWith { expected },
            types.associateWith { parse("""{"type": "$it", "name": "a", "query": "x", $options}""")?.traits },
        )
        assertEquals(
            listOf(VariableTraits.Place.CHIP, VariableTraits.Place.MENU),
            listOf(0, 3).map { parse("""{"type": "custom", "name": "a", "hide": $it}""")?.run { traits.place } },
        )
    }

    @Test
    fun `reads the options that a query variable adds`() {
        val none = """{"text": "None", "value": "", "properties": {"zone": "a"}}"""
        val options = """[$none, {"value": 2}, {"text": "no value"}]"""
        val places =
            listOf("before", "after", "sorted", "").map { place ->
                val order = """"staticOptionsOrder": "$place", "regexApplyTo": "text""""
                parse("""{"type": "query", "name": "a", "query": "x", "staticOptions": $options, $order}""")
                    .cast<Variable.Query>()
            }

        val fixed = listOf(VariableOption("None", value = "", fields = mapOf("zone" to "a")), option("2"))
        assertTrue(places.all { it.fixed?.options == fixed && it.isTextFiltered })
        assertEquals(
            listOf(FixedPlace.BEFORE, FixedPlace.AFTER, FixedPlace.SORTED, FixedPlace.BEFORE),
            places.map { it.fixed?.place },
        )
        val plain =
            parse("""{"type": "query", "name": "a", "query": "x", "staticOptions": []}""").cast<Variable.Query>()
        assertNull(plain.fixed)
        assertFalse(plain.isTextFiltered)
    }

    @Test
    fun `reads the values of a switch in both forms`() {
        val named = parse("""{"type": "switch", "name": "a", "enabledValue": "on", "disabledValue": "off"}""")
        val listed = parse("""{"type": "switch", "name": "a", "options": [{"value": "on"}, {"value": "off"}]}""")
        val empty = parse("""{"type": "switch", "name": "a"}""")

        assertEquals(
            listOf("on" to "off", "on" to "off", "true" to "false"),
            listOf(named, listed, empty).map { it.cast<Variable.Switch>().run { onValue to offValue } },
        )
    }

    @Test
    fun `reads the ad hoc filters`() {
        val variable =
            parse(
                """
                {"type": "adhoc", "name": "a", "datasource": {"type": "prometheus"}, "enableGroupBy": true,
                 "filters": [{"key": "job", "operator": "=|", "value": "x", "values": ["x", "y"]},
                             {"key": "env", "operator": "!=", "value": "test"},
                             {"key": "env", "operator": "~~", "value": "unknown"}, {"key": "env", "operator": "="},
                             {"key": "zone", "operator": "groupBy", "value": "", "origin": "dashboard"}],
                 "baseFilters": [{"key": "app", "operator": "=~", "value": "a.*"}],
                 "defaultKeys": [{"text": "Job", "value": "job"}, {"text": "env"}]}
                """.trimIndent(),
            ).cast<Variable.Filters>()

        val job = LabelFilter(label = "job", operator = Operator.ONE_OF, values = listOf("x", "y"))
        val env = LabelFilter(label = "env", operator = Operator.NOT_EQUAL, values = listOf("test"))
        assertEquals(VariableValue.Filtered(listOf(job, env), groups = listOf("zone")), variable.saved)
        assertEquals(listOf(LabelFilter("app", operator = Operator.MATCHES, values = listOf("a.*"))), variable.base)
        assertEquals(listOf("job", "env"), variable.labels)
        assertEquals("prometheus", variable.sourceUid)
        assertTrue(variable.hasGroups)
        assertNull(parse("""{"type": "adhoc", "name": "a", "defaultKeys": []}""").cast<Variable.Filters>().labels)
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
