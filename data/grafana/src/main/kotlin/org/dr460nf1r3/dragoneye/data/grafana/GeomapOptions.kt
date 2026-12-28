package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection.Arrow
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dimension
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Comparison
import org.dr460nf1r3.dragoneye.core.dashboard.model.GeomapContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapFigure
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapLayer
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapLocation
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapView

private const val TYPE = "type"
private const val STYLE = "style"
private const val GAZETTEER = "gazetteer"
private const val LEGEND = "showLegend"
private const val COUNTRIES = "public/maps/countries.geojson"
private const val HEAT_RADIUS = 5f
private const val HEAT_BLUR = 15f
private const val ROUTE_WIDTH = 2f
private val WEIGHT = Dimension.Scale(fixed = 1f, min = 0f, max = 1f)
private val ARROWS = mapOf(1 to Arrow.FORWARD, -1 to Arrow.REVERSE, 2 to Arrow.BOTH)

private val REGIONS =
    mapOf(
        "north-america" to MapView.Place(longitude = -100.0, latitude = 40.0),
        "south-america" to MapView.Place(longitude = -60.0, latitude = -20.0),
        "europe" to MapView.Place(longitude = 14.0, latitude = 46.0),
        "africa" to MapView.Place(longitude = 30.0, latitude = 0.0),
        "west-asia" to MapView.Place(longitude = 53.0, latitude = 26.0),
        "s-asia" to MapView.Place(longitude = 80.0, latitude = 19.5),
        "se-asia" to MapView.Place(longitude = 106.0, latitude = 10.0),
        "e-asia" to MapView.Place(longitude = 120.0, latitude = 33.0),
        "australia" to MapView.Place(longitude = 135.0, latitude = -25.0),
        "oceania" to MapView.Place(longitude = -140.0, latitude = -10.0),
    )
private val COMPARISONS =
    mapOf(
        "eq" to Comparison.EQUAL,
        "neq" to Comparison.NOT_EQUAL,
        "gt" to Comparison.GREATER,
        "gte" to Comparison.GREATER_OR_EQUAL,
        "lt" to Comparison.LOWER,
        "lte" to Comparison.LOWER_OR_EQUAL,
    )

/**
 * Ported from public/app/plugins/panel/geomap/view.ts and
 * public/app/plugins/panel/geomap/migrations.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun geomapOf(options: JsonObject): GeomapContent =
    GeomapContent(
        layers = options.groups("layers").map(::layerOf),
        view = viewOf(options.group("view")),
        baseMap = options.group("basemap").filledText(TYPE)?.takeIf { it != "default" },
    )

private fun layerOf(layer: JsonObject) =
    MapLayer(
        name = layer.text("name").orEmpty(),
        figure = figureOf(layer.filledText(TYPE) ?: "markers", layer.group("config")),
        location = locationOf(layer.group("location")),
        query = layer.group("filterData").filledText("options"),
        opacity = layer.length("opacity") ?: 1f,
    )

private fun figureOf(
    type: String,
    config: JsonObject,
): MapFigure =
    when (type) {
        "markers" -> {
            MapFigure.Markers(style = config.markerStyle(), hasLegend = config.flag(LEGEND) != false)
        }

        "route" -> {
            MapFigure.Route(style = config.routeStyle(), arrow = config.arrow())
        }

        "network" -> {
            MapFigure.Network(
                nodes = mapStyleOf(config.group(STYLE)),
                edges = mapStyleOf(config.group("edgeStyle")),
                arrow = config.arrow(),
                hasLegend = config.flag(LEGEND) == true,
            )
        }

        "heatmap" -> {
            MapFigure.Heat(
                weight = config.scaleOf("weight", WEIGHT) ?: WEIGHT,
                radius = config.length("radius") ?: HEAT_RADIUS,
                blur = config.length("blur") ?: HEAT_BLUR,
            )
        }

        "last-point-tracker" -> {
            MapFigure.LastPoint
        }

        "geojson" -> {
            shapesOf(config)
        }

        else -> {
            MapFigure.Other(type)
        }
    }

private fun shapesOf(config: JsonObject) =
    MapFigure.Shapes(
        address = config.filledText("src") ?: COUNTRIES,
        style = mapStyleOf(config.group(STYLE)),
        rules = config.groups("rules").filter { STYLE in it }.mapNotNull(::ruleOf),
    )

private fun ruleOf(rule: JsonObject): MapFigure.Rule? {
    val check = rule.group("check")
    val comparison = COMPARISONS[check.text("operation")] ?: return null
    return MapFigure.Rule(
        property = check.text("property").orEmpty(),
        comparison = comparison,
        value = check.text("value") ?: "null",
        style = mapStyleOf(rule.group(STYLE)),
    )
}

// The markers of Grafana 8 have no group with a style.
private fun JsonObject.markerStyle(): MapStyle {
    if (STYLE in this) return mapStyleOf(group(STYLE))
    val style = mapStyleOf(this)
    return style.copy(
        opacity = length("fillOpacity") ?: style.opacity,
        symbol = filledText("shape")?.let { Dimension.Text("img/icons/marker/$it.svg") } ?: style.symbol,
    )
}

private fun JsonObject.routeStyle(): MapStyle =
    if (STYLE in this) mapStyleOf(group(STYLE)) else MapStyle(opacity = 1f, lineWidth = ROUTE_WIDTH)

private fun JsonObject.arrow(): Arrow = ARROWS[whole("arrow")] ?: Arrow.NONE

private fun locationOf(location: JsonObject): MapLocation {
    val gazetteer = location.filledText(GAZETTEER)
    return when (location.text("mode")) {
        "coords" -> {
            MapLocation
                .Coordinates(latitude = location.filledText("latitude"), longitude = location.filledText("longitude"))
        }

        "geohash" -> {
            MapLocation.Geohash(location.filledText("geohash"))
        }

        "lookup" -> {
            MapLocation.Lookup(field = location.filledText("lookup"), gazetteer = gazetteer)
        }

        else -> {
            MapLocation.Automatic(gazetteer)
        }
    }
}

private fun viewOf(view: JsonObject): MapView {
    val id = view.text("id")
    val zoom = view.limited("zoom")
    if (id == "fit") {
        return MapView.Data(
            layer = if (view.flag("allLayers") == false) view.text("layer") else null,
            isLastOnly = view.flag("lastOnly") == true,
            maxZoom = zoom ?: view.limited("maxZoom"),
            padding = view.length("padding") ?: MapView.Data().padding,
        )
    }
    val place =
        if (id == "coords") {
            MapView.Place(longitude = view.limited("lon") ?: 0.0, latitude = view.limited("lat") ?: 0.0)
        } else {
            REGIONS[id] ?: MapView.Place()
        }
    return place.copy(zoom = zoom ?: place.zoom)
}
