package org.dr460nf1r3.dragoneye.core.diagram.geomap

import org.dr460nf1r3.dragoneye.core.chart.mark.ShownFrame
import org.dr460nf1r3.dragoneye.core.dashboard.geo.GeoPoint
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapFigure
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapLayer
import org.dr460nf1r3.dragoneye.core.diagram.DiagramRequest
import org.dr460nf1r3.dragoneye.core.diagram.nodegraph.graphFrames

/** Turns the layers of a map and their data into what the map draws. */
internal class LayerDrawing(
    private val request: DiagramRequest,
    private val files: MapFiles,
    private val coordinates: Coordinates,
) {
    private val texts = LayerTexts(request.words)

    /** Null for a layer that the app does not draw. */
    suspend fun draw(
        index: Int,
        layer: MapLayer,
    ): DrawnLayer? {
        val name = texts.nameOf(layer.name, index)
        return when (val figure = layer.figure) {
            is MapFigure.Other -> {
                null
            }

            is MapFigure.Shapes -> {
                shapes(name, layer, figure)
            }

            is MapFigure.Network -> {
                network(name = name, index = index, layer = layer, figure = figure)
            }

            is MapFigure.Markers -> {
                val look = request.input.files.lookOf(figure.style, layer.opacity)
                rows(name = name, index = index, layer = layer) { it.markers(figure, look) }
            }

            is MapFigure.Route -> {
                rows(name = name, index = index, layer = layer) { it.route(figure) }
            }

            is MapFigure.Heat -> {
                rows(name = name, index = index, layer = layer) { it.heat(figure) }
            }

            is MapFigure.LastPoint -> {
                rows(name = name, index = index, layer = layer) { it.target() }
            }
        }
    }

    // As in Grafana, the filter does not count if the panel no longer has its query.
    private fun framesOf(layer: MapLayer): List<ShownFrame> {
        val own = request.frames.filter { it.frame.refId == layer.query }
        val isKnown = own.isNotEmpty() || request.input.panel.run { targets.any { it.refId == layer.query } }
        return if (isKnown) own else request.frames
    }

    private suspend fun rows(
        name: String,
        index: Int,
        layer: MapLayer,
        draw: (RowLayer) -> DrawnLayer,
    ): DrawnLayer {
        val frame = framesOf(layer).firstOrNull()
        val points = frame?.placesBy(layer.location, files)
        if (frame == null || points == null) {
            return DrawnLayer(name, notice = texts.noPlaces(name).takeIf { frame != null })
        }
        val shown = if (layer.figure == MapFigure.LastPoint) points.lastOnly() else points
        val placed = PlacedRows(index = index, frame = frame, points = shown, coordinates = coordinates)
        val drawn =
            DrawnLayer(
                name = name,
                places = placed.places,
                notice = texts.missing(name, placed, gaps = points.count { it == null }),
            )
        return draw(RowLayer(drawn = drawn, frame = frame, placed = placed, texts = texts))
    }

    private fun List<GeoPoint?>.lastOnly() = mapIndexed { row, point -> point.takeIf { row == lastIndex } }

    private suspend fun network(
        name: String,
        index: Int,
        layer: MapLayer,
        figure: MapFigure.Network,
    ): DrawnLayer {
        val frames = framesOf(layer)
        val (nodes, edges) = frames.graphFrames()
        val points = nodes.takeIf { edges != null }?.placesBy(layer.location, files)
        return when {
            frames.isEmpty() -> {
                DrawnLayer(name)
            }

            nodes == null || edges == null || points == null -> {
                DrawnLayer(name, notice = texts.noPlaces(name))
            }

            else -> {
                val placed = PlacedRows(index = index, frame = nodes, points = points, coordinates = coordinates)
                NetworkLayer(index = index, figure = figure, nodes = nodes, edges = edges, texts = texts)
                    .draw(name, placed, request.input.files.lookOf(figure.nodes, layer.opacity))
            }
        }
    }

    private suspend fun shapes(
        name: String,
        layer: MapLayer,
        figure: MapFigure.Shapes,
    ): DrawnLayer {
        val features = files.features(figure.address).orEmpty()
        val styled =
            features.map { feature -> feature to (figure.rules.find { it.fits(feature) }?.style ?: figure.style) }
        val looks = styled.map { it.second }.distinct().associateWith { request.input.files.lookOf(it, layer.opacity) }
        val shapes =
            styled.mapNotNull { (feature, style) ->
                feature.shapeWith(style)?.run { copy(opacity = opacity * layer.opacity) }
            }
        val marks = styled.flatMap { (feature, style) -> feature.marksWith(style, looks.getValue(style)) }
        return DrawnLayer(
            name = name,
            parts =
                listOfNotNull(
                    MapPart.Shapes(shapes).takeIf { shapes.isNotEmpty() },
                    MapPart.Marks(marks).takeIf { marks.isNotEmpty() },
                ),
            places = shapes.flatMap { listOf(it.bounds.topLeft, it.bounds.bottomRight) } + marks.map { it.at },
            description = listOf(name, texts.places(features.size)).joinToString(),
        )
    }
}
