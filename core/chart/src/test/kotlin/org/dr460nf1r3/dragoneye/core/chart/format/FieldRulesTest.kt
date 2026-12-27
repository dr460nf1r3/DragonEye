package org.dr460nf1r3.dragoneye.core.chart.format

import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.ColumnType
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis
import org.junit.Assert.assertEquals
import org.junit.Test

class FieldRulesTest {
    private val receive = numberField(displayName = "receive")

    @Test
    fun `an override changes only its own options`() {
        val defaults =
            FieldOptions(
                unit = "Bps",
                graph = GraphStyle(fillOpacity = 40, axis = Axis(softMin = 0.0, softMax = 9.0)),
            )
        val override = FieldOptions(decimals = 1, graph = GraphStyle(lineWidth = 3, axis = Axis(softMax = 5.0)))

        assertEquals(
            FieldOptions(
                unit = "Bps",
                decimals = 1,
                graph = GraphStyle(fillOpacity = 40, lineWidth = 3, axis = Axis(softMin = 0.0, softMax = 5.0)),
            ),
            optionsOf(defaults, Matcher.ByName("receive") to override),
        )
    }

    @Test
    fun `the last matching override wins`() {
        val options =
            optionsOf(
                FieldOptions(),
                Matcher.ByName("receive") to FieldOptions(unit = "a"),
                Matcher.ByType(ColumnType.NUMBER) to FieldOptions(unit = "b"),
                Matcher.ByName("other") to FieldOptions(unit = "c"),
            )

        assertEquals("b", options.unit)
    }

    @Test
    fun `matches by pattern, type and query`() {
        listOf(
            Matcher.ByRegexp("/^REC/i") to true,
            Matcher.ByRegexp("rec") to false,
            Matcher.ByRegexp("rec.*") to true,
            Matcher.ByRegexp("/[/") to false,
            Matcher.ByRegexp("/^REC/ig") to false,
            Matcher.ByRegexp("/^rec/x") to false,
            Matcher.ByRegexp("/rec") to false,
            Matcher.ByType(ColumnType.STRING) to false,
            Matcher.ByFrameRefId("A") to true,
            Matcher.ByFrameRefId("B") to false,
        ).forEach { (matcher, isMatch) ->
            val unit = optionsOf(FieldOptions(), matcher to FieldOptions(unit = "x")).unit

            assertEquals(matcher.toString(), isMatch, unit == "x")
        }
    }

    private fun optionsOf(
        defaults: FieldOptions,
        vararg overrides: Pair<Matcher, FieldOptions>,
    ) = FieldRules(defaults, overrides.map { (matcher, options) -> FieldRules.Override(matcher, options) })
        .optionsFor(receive, frameOf(receive), listOf(frameOf(receive)))
}
