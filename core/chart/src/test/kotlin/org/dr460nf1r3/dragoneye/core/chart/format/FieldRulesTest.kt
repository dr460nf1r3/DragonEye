package org.dr460nf1r3.dragoneye.core.chart.format

import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.ColumnType
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldVisibility
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds
import org.junit.Assert.assertEquals
import org.junit.Test

private val EACH_OPTION =
    FieldOptions(
        unit = "s",
        decimals = 1,
        min = 1.0,
        max = 2.0,
        thresholds = Thresholds(Thresholds.Mode.ABSOLUTE, emptyList()),
        mappings = emptyList(),
        displayName = "a",
        noValue = "-",
        color = FieldColor(mode = "fixed", fixed = "red"),
        graph =
            GraphStyle(
                drawing = GraphStyle.Drawing.BARS,
                interpolation = GraphStyle.Interpolation.SMOOTH,
                lineWidth = 3,
                fillOpacity = 4,
                points = GraphStyle.Points.NEVER,
                gaps = GraphStyle.Gaps.Connected,
                stacking = GraphStyle.Stacking(GraphStyle.Stacking.Mode.NORMAL, "A"),
                axis =
                    Axis(
                        placement = Axis.Placement.RIGHT,
                        label = "b",
                        softMin = 1.0,
                        softMax = 2.0,
                        scale = Axis.Scale.SymmetricLogarithmic(base = 2, linearThreshold = 3.0),
                        hasCenteredZero = true,
                    ),
                thresholds = GraphStyle.ThresholdStyle.LINE,
                transform = GraphStyle.Transform.NEGATIVE_Y,
                longestStepMilliseconds = 5,
            ),
        cell =
            CellStyle(
                look = CellStyle.Look.Pill,
                alignment = CellStyle.Alignment.CENTER,
                width = 1,
                minWidth = 2,
                isHeaderHidden = true,
                isWrapped = true,
                footer = emptyList(),
            ),
        visibility = FieldVisibility(isHidden = true, isHiddenInLegend = true, isHiddenInTooltip = true),
        links = listOf(DataLink(title = "a", url = "/d/a")),
    )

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
    fun `an override can change each option, and one without a value changes none`() {
        val empty =
            FieldOptions(graph = GraphStyle(axis = Axis()), cell = CellStyle(), visibility = FieldVisibility())

        assertEquals(EACH_OPTION, optionsOf(empty, Matcher.ByName("receive") to EACH_OPTION))
        assertEquals(EACH_OPTION, optionsOf(EACH_OPTION, Matcher.ByName("receive") to empty))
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
