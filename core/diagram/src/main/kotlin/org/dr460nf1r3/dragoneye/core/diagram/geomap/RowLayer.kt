package org.dr460nf1r3.dragoneye.core.diagram.geomap

import org.dr460nf1r3.dragoneye.core.chart.mark.MarkColor
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkRamp
import org.dr460nf1r3.dragoneye.core.chart.mark.ShownFrame
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapFigure
import org.dr460nf1r3.dragoneye.core.diagram.dimension.FieldValues
import org.dr460nf1r3.dragoneye.core.diagram.dimension.find

private const val TARGET_RADIUS = 8f
private const val ROUTE_ARROW = 2.25f
private const val HEAT_RAMP = "continuous-YlRd"
private val TARGET_COLOR = MarkColor.named("blue")

/**
 * The layers that have one mark for each row of a frame.
 * Ported from public/app/plugins/panel/geomap/layers/data/markersLayer.tsx,
 * public/app/plugins/panel/geomap/layers/data/routeLayer.tsx,
 * public/app/plugins/panel/geomap/layers/data/heatMap.tsx and
 * public/app/plugins/panel/geomap/layers/data/lastPointTracker.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal class RowLayer(
    private val drawn: DrawnLayer,
    private val frame: ShownFrame,
    private val placed: PlacedRows,
    private val texts: LayerTexts,
) {
    fun markers(
        figure: MapFigure.Markers,
        look: MapMark.Look,
    ): DrawnLayer {
        val values = StyleValues(figure.style, frame)
        return drawn.copy(
            parts = listOf(MapPart.Marks(placed.marks(values, look))),
            items = placed.items(values::sizeAt),
            legend = if (figure.hasLegend) values.legend(drawn.name) else emptyList(),
            description = texts.describe(drawn.name, placed, values.measured),
        )
    }

    fun route(figure: MapFigure.Route): DrawnLayer {
        val values = StyleValues(figure.style, frame)
        val stops =
            placed.rows.map { (row, point) ->
                MapTrack.Stop(at = point.onPlane(), color = values.colorAt(row), width = values.sizeAt(row))
            }
        return drawn.copy(
            parts = if (stops.isEmpty()) emptyList() else listOf(MapPart.Tracks(listOf(trackOf(stops, figure)))),
            items = placed.items { row -> values.sizeAt(row) / 2 },
            legend = values.legend(drawn.name).takeIf { values.measured.isNotEmpty() }.orEmpty(),
            description = texts.describe(drawn.name, placed, values.measured),
        )
    }

    fun target(): DrawnLayer =
        drawn.copy(
            parts =
                listOf(
                    MapPart.Marks(
                        placed.rows.map { (_, point) ->
                            MapMark(
                                at = point.onPlane(),
                                radius = TARGET_RADIUS,
                                color = TARGET_COLOR,
                                look = MapMark.Look(MapSymbol.Target),
                            )
                        },
                    ),
                ),
            items = placed.items { TARGET_RADIUS },
            description = texts.describe(drawn.name, placed, emptyList()),
        )

    fun heat(figure: MapFigure.Heat): DrawnLayer {
        val weights = FieldValues(listOf(frame)).scaleOf(figure.weight)
        val field = frame.find(figure.weight.field)
        val colored = field ?: frame.fields.firstOrNull { it.field.column is Column.Numbers }
        val mode = colored?.run { options.color?.mode }
        val heat =
            MapPart.Heat(
                points = drawn.places,
                weights =
                    placed.rows.map { (row, _) ->
                        weights.sizeAt(row).coerceIn(minimumValue = 0f, maximumValue = 1f)
                    },
                radius = figure.radius.coerceAtLeast(0f),
                blur = figure.blur.coerceAtLeast(0f),
                ramp = MarkRamp.named(mode) ?: checkNotNull(MarkRamp.named(HEAT_RAMP)),
            )
        return drawn.copy(
            parts = listOf(heat),
            items = placed.items { figure.radius },
            description = texts.describe(drawn.name, placed, listOfNotNull(field)),
        )
    }

    private fun trackOf(
        stops: List<MapTrack.Stop>,
        figure: MapFigure.Route,
    ) = MapTrack(stops, figure.arrow, ROUTE_ARROW)
}
