package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasElement
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasPlace
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasPlace.Side
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dimension
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FlameGraphContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GeomapContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.GridPosition
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapFigure
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapLayer
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapView
import org.dr460nf1r3.dragoneye.core.dashboard.model.NodeGraphContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.TracesContent
import org.dr460nf1r3.dragoneye.feature.dashboards.CONTENT
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.RANGE
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResult
import org.dr460nf1r3.dragoneye.feature.dashboards.panel

private const val START = 1_767_225_600_000.0

private val SERVICES =
    listOf(
        frame("nodes", "id" to texts("gateway", "shop", "stock"), "mainstat" to numbers(120.0, 90.0, 40.0)),
        frame(
            "edges",
            "id" to texts("a", "b"),
            "source" to texts("gateway", "shop"),
            "target" to texts("shop", "stock"),
        ),
    )
private val CITIES =
    frame(
        "cities",
        "city" to texts("Berlin", "Rome", "Oslo"),
        "latitude" to numbers(52.5, 41.9, 59.9),
        "longitude" to numbers(13.4, 12.5, 10.8),
    )
private val PROFILE =
    frame(
        "profile",
        "level" to numbers(0.0, 1.0, 2.0, 1.0),
        "value" to numbers(100.0, 70.0, 50.0, 30.0),
        "self" to numbers(0.0, 20.0, 50.0, 30.0),
        "label" to texts("total", "main", "work", "idle"),
    )
private val TRACE =
    frame(
        "trace",
        "spanID" to texts("a", "b", "c"),
        "parentSpanID" to texts("", "a", "b"),
        "serviceName" to texts("gateway", "shop", "database"),
        "operationName" to texts("GET /cart", "load cart", "SELECT items"),
        "startTime" to numbers(START, START + 10, START + 30),
        "duration" to numbers(120.0, 90.0, 40.0),
    )

/** A dashboard with a panel of each type of `core:diagram`. */
internal val DIAGRAMS =
    listOf(
        diagram(place = 0, title = "Services", content = NodeGraphContent()) to SERVICES,
        diagram(place = 1, title = "Plant", content = plant()) to listOf(PROFILE),
        diagram(place = 2, title = "Cities", content = cities()) to listOf(CITIES),
        diagram(place = 3, title = "Profile", content = FlameGraphContent()) to listOf(PROFILE),
        diagram(place = 4, title = "Request", content = TracesContent) to listOf(TRACE),
    ).let { panels ->
        CONTENT.copy(
            rows = listOf(PanelRow(key = "0", title = null, isCollapsed = false, panels = panels.map { it.first })),
            results =
                panels.associate { (panel, frames) ->
                    panel.key to PanelResult(PanelState.Ready(PanelData(frames, errors = emptyMap()), RANGE, NOW))
                },
        )
    }

private fun diagram(
    place: Int,
    title: String,
    content: PanelContent,
) = panel(
    key = title,
    grid = GridPosition(x = place % 2 * 12, y = place / 2 * 5, width = 12, height = 5),
    content = content,
)

private fun cities() =
    GeomapContent(listOf(MapLayer("Cities", MapFigure.Markers(hasLegend = false))), MapView.Data(padding = 20f))

private fun plant() =
    CanvasContent(
        listOf("Tank" to 0f, "Pump" to 160f).map { (name, left) ->
            CanvasElement(
                name = name,
                figure = CanvasFigure.Shape(CanvasFigure.Form.RECTANGLE, CanvasFigure.Label(Dimension.Text(name))),
                place = CanvasPlace(horizontal = Side(start = left), vertical = Side(length = 60f)),
                background = Dimension.Color("blue"),
            )
        },
    )

private fun texts(vararg values: String) = Column.Texts(values.toList())

private fun numbers(vararg values: Double) = Column.Numbers(values.toList())

private fun frame(
    name: String,
    vararg columns: Pair<String, Column>,
) = Frame(
    refId = "A",
    name = name,
    fields =
        columns.map { (field, column) ->
            Field(name = field, labels = emptyMap(), displayName = null, column = column, options = FieldOptions())
        },
)
