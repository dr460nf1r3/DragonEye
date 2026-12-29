package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.PanelTransformer.Zones
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.flags
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.problemOf
import org.dr460nf1r3.dragoneye.core.transform.shownAs
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.dr460nf1r3.dragoneye.core.transform.times
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * Texts with references to fields. Ported from
 * packages/grafana-data/src/transformations/transformers/calculateField.test.ts of Grafana 13.4.0 (Apache-2.0).
 */
class CalculateTemplateTest {
    private val names =
        frameOf(texts("test1", "alpha", "beta"), texts("test2", "apple", "banana"), numbers("test3", 1, 2))

    @Test
    fun `builds a text from fields and other text`() {
        val fields = template(names, "${field("test2")} (${field("test1")}): ${field("test3")}").single().fields

        assertEquals(names.fields + texts("Template", "apple (alpha): 1", "banana (beta): 2"), fields)
        assertEquals(listOf("static text", "static text"), textsOf(names, "static text"))
    }

    @Test
    fun `a reference can have each name`() {
        val frame =
            frameOf(texts("host.name", "web-1"), numbers("status code", 404), texts("""say "it's" C:\temp""", "ok"))

        assertEquals(
            listOf("web-1 404 ok"),
            textsOf(
                frame,
                $$"""${__data.fields[\"host.name\"]} ${__data.fields['status code']} """ +
                    $$"""${__data.fields[\"say \\\"it's\\\" C:\\\\temp\"]}""",
            ),
        )
    }

    @Test
    fun `writes numbers with their unit and decimals`() {
        val load = numbers("Load", 12.345).run { copy(options = options.copy(unit = "percent", decimals = 1)) }
        val share = numbers("Share", 0.5).run { copy(options = options.copy(unit = "percentunit")) }
        val frame = frameOf(numbers("Min", 26.631780466), numbers("Max", -6.789123), load, share)
        val text = "${field("Min")} : ${field("Max")} (${field("Load")}) ${field("Share")}"

        assertEquals(listOf("26.6 : -6.79 (12.3%) 50%"), textsOf(frame, text))
        assertEquals(listOf("26.632 : -6.789 (12.345%) 50.000%"), textsOf(frame, text, """, "decimals": 3"""))
    }

    @Test
    fun `a unit that the app cannot write here is a problem`() {
        val size = numbers("Size", 1).run { copy(options = options.copy(unit = "bytes")) }
        val options = """{"mode": "template", "template": {"template": "${field("Size")}"}}"""

        assertEquals(
            "A template cannot write the unit bytes.",
            listOf(frameOf(size)).problemOf("calculateField", options),
        )
        assertEquals(listOf("x"), textsOf(frameOf(size), "x"))
    }

    @Test
    fun `a missing value and a missing field are empty`() {
        val frame = frameOf(texts("host", "a", null), flags("up", listOf(true, false)))

        assertEquals(listOf("[a] true", "[] false"), textsOf(frame, "[${field("host")}] ${field("up")}"))
        assertEquals(listOf("alpha-", "beta-"), textsOf(names, "${field("test1")}-${field("missing")}"))
        assertEquals(listOf(names), template(names, field("missing")))
    }

    @Test
    fun `a reference finds the shown name first`() {
        val speed = frameOf(numbers("Value", 7).shownAs("Speed"))
        val host = texts("hostname", "web-1").shownAs("Host")
        val old = texts("Host", "legacy-1").shownAs("Legacy host")

        assertEquals(listOf("7 km/h"), textsOf(speed, "${field("Speed")} km/h"))
        assertEquals(listOf("7 km/h"), textsOf(speed, "${field("Value")} km/h"))
        assertEquals(listOf("web-1"), textsOf(frameOf(host, old), field("Host")))
        assertEquals(listOf(2, 1), template(frameOf(host), frameOf(old), text = field("Host")).map { it.fields.size })
    }

    @Test
    fun `writes a time in the zone of the panel`() {
        val zones = Zones(panel = ZoneId.of("Asia/Tokyo"), device = ZoneOffset.UTC)
        val template = """"template": {"template": "${field("Time")}"}"""
        val options = """{"mode": "template", $template, "replaceFields": true, "timeSeries": false}"""
        val cases =
            mapOf(
                times("Time", 1_700_000_000_000) to texts("Template", "2023-11-15 07:13:20"),
                times("Time", 1_700_000_000_000, 1_700_000_000_001) to
                    texts("Template", "2023-11-15 07:13:20.000", "2023-11-15 07:13:20.001"),
            )

        cases.forEach { (time, expected) ->
            assertEquals(listOf(frameOf(expected)), listOf(frameOf(time)).after("calculateField", options, zones))
        }
    }

    @Test
    fun `other text with a dollar stays`() {
        val other = $$"${__data.fields.test1.numeric}"

        assertEquals(listOf("$5 $other alpha", "$5 $other beta"), textsOf(names, "$5 $other ${field("test1")}"))
    }

    @Test
    fun `the text can replace the other fields`() {
        val more = """, "x": 0}, "replaceFields": true, "alias": "Label", "index": {"asPercentile": false"""
        val kept = """, "x": 0}, "replaceFields": true, "index": {"asPercentile": false"""

        assertEquals(
            listOf(texts("Label", "alpha/1", "beta/2").shownAs("Label")),
            template(names, text = "${field("test1")}/${field("test3")}", more = more).single().fields,
        )
        assertEquals(
            listOf(SERIES_BC.fields.first(), texts("Template", "first", "second")),
            template(SERIES_BC, text = field("D"), more = kept).single().fields,
        )
        assertEquals(listOf(names), template(names, text = ""))
    }

    private fun field(name: String) = $$"${__data.fields.$$name}"

    private fun template(
        vararg frames: Frame,
        text: String,
        more: String = "",
    ) = calculated(*frames, options = """"mode": "template", "template": {"template": "$text"$more}""")

    private fun template(
        frame: Frame,
        text: String,
    ) = template(frame, text = text, more = "")

    private fun textsOf(
        frame: Frame,
        text: String,
        more: String = "",
    ) = (
        template(frame, text = text, more = more)
            .single()
            .fields
            .last()
            .column as Column.Texts
    ).values
}
