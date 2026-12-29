package org.dr460nf1r3.dragoneye.core.chart.format

import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation.Standard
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
import org.dr460nf1r3.dragoneye.core.dashboard.model.ValueMapping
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
        hasOwnRange = true,
        links = listOf(DataLink(title = "c", url = "https://a.example/")),
    )

/** Some cases are ported from packages/grafana-data/src/field/fieldOverrides.test.ts of Grafana 13.4.0 (Apache-2.0). */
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
    fun `the links of all matching overrides are before the ones of the query and the defaults`() {
        fun linked(name: String) = FieldOptions(links = listOf(DataLink(title = name, url = "https://a.example/$name")))

        val links =
            optionsOf(
                linked("default"),
                Matcher.ByName("receive") to linked("first"),
                Matcher.ByName("receive") to linked("second"),
                fromSource = linked("query"),
            ).links

        assertEquals(listOf("second", "first", "query", "default"), links?.map { it.title })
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

    @Test
    fun `the data source wins over the defaults, and an override wins over both`() {
        val fromSource = FieldOptions(unit = "s", decimals = 2, graph = GraphStyle(lineWidth = 3))
        val defaults = FieldOptions(unit = "ms", min = 0.0, graph = GraphStyle(lineWidth = 1, fillOpacity = 10))

        assertEquals(
            FieldOptions(unit = "s", decimals = 1, min = 0.0, graph = GraphStyle(lineWidth = 3, fillOpacity = 10)),
            optionsOf(defaults, Matcher.ByName("receive") to FieldOptions(decimals = 1), fromSource = fromSource),
        )
    }

    @Test
    fun `the thresholds of the data source get the base of the panel only if they have none`() {
        val defaults = FieldOptions(thresholds = absolute(null to "blue", 80.0 to "red"))
        val cases =
            mapOf(
                absolute(50.0 to "green") to absolute(null to "blue", 50.0 to "green"),
                absolute(null to "red", 9.0 to "green") to absolute(null to "red", 9.0 to "green"),
            )

        cases.forEach { (own, expected) ->
            assertEquals(expected, optionsOf(defaults, fromSource = FieldOptions(thresholds = own)).thresholds)
        }
    }

    // Grafana uses the first mapping that fits.
    @Test
    fun `the mappings of an override come before the others`() {
        val (panel, first, second) =
            listOf("panel", "first", "second").map { listOf(ValueMapping.Exact(it, ValueMapping.Display(it, null))) }
        val name = Matcher.ByName("receive")

        val mappings =
            optionsOf(
                FieldOptions(mappings = panel),
                name to FieldOptions(mappings = first),
                name to FieldOptions(unit = "s"),
                name to FieldOptions(mappings = second),
            ).mappings

        assertEquals(second + first + panel, mappings)
        val fromSource = FieldOptions(mappings = first)
        assertEquals(first, optionsOf(FieldOptions(mappings = panel), fromSource = fromSource).mappings)
    }

    @Test
    fun `the calculations below a column add up between the overrides, but not with those of the panel`() {
        fun footer(vararg calculations: Calculation) = FieldOptions(cell = CellStyle(footer = calculations.toList()))
        val name = Matcher.ByName("receive")
        val number = Matcher.ByType(ColumnType.NUMBER)

        val both = optionsOf(footer(Standard.SUM), number to footer(Standard.MAX), name to footer(Standard.COUNT))
        val none = optionsOf(footer(Standard.SUM), name to footer())

        assertEquals(listOf(Standard.COUNT, Standard.MAX), both.cell?.footer)
        assertEquals(emptyList<Calculation>(), none.cell?.footer)
    }

    private fun absolute(vararg steps: Pair<Double?, String>) =
        Thresholds(Thresholds.Mode.ABSOLUTE, steps.map { (start, color) -> Thresholds.Step(start, color) })

    private fun optionsOf(
        defaults: FieldOptions,
        vararg overrides: Pair<Matcher, FieldOptions>,
        fromSource: FieldOptions = FieldOptions(),
    ): FieldOptions {
        val field = receive.copy(options = fromSource)
        return FieldRules(defaults, overrides.map { (matcher, options) -> FieldRules.Override(matcher, options) })
            .optionsFor(field, frameOf(field), listOf(frameOf(field)))
    }
}
