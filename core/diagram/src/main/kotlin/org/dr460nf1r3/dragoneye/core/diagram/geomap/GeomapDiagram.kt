package org.dr460nf1r3.dragoneye.core.diagram.geomap

import org.dr460nf1r3.dragoneye.core.dashboard.model.GeomapContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapFigure
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapStyle
import org.dr460nf1r3.dragoneye.core.diagram.Diagram
import org.dr460nf1r3.dragoneye.core.diagram.DiagramRequest
import org.dr460nf1r3.dragoneye.core.diagram.R
import org.dr460nf1r3.dragoneye.core.diagram.canvas.panelSize

private const val OUTLINES = "maps/countries.geojson"

/** The layers of the dashboard over the outlines of the countries. No tile server gets a request. */
internal suspend fun geomapDiagram(
    request: DiagramRequest,
    content: GeomapContent,
): Diagram {
    val words = request.words
    val hasRows = request.frames.any { shown -> shown.fields.any { it.field.column.size > 0 } }
    if (!hasRows && content.layers.none { it.figure is MapFigure.Shapes }) {
        return Diagram.Message(words.getString(R.string.diagram_no_data))
    }
    val files = MapFiles(request.input.files, words)
    val land = files.features(OUTLINES).orEmpty().mapNotNull { it.shapeWith(MapStyle()) }
    val coordinates = Coordinates(words, request.locale)
    val drawing = LayerDrawing(request, files, coordinates)
    val layers = content.layers.mapIndexedNotNull { index, layer -> drawing.draw(index, layer) }
    val panel = request.input.panel
    val start =
        content.view.startOf(
            layers = layers.map { it.name to it.places },
            panel = panelSize(panel.grid, hasTitle = panel.title.isNotBlank()),
        )
    val others = content.layers.mapNotNull { (it.figure as? MapFigure.Other)?.typeName }
    val texts = layers.map { it.description }.filter { it.isNotEmpty() }.joinToString(". ")
    return Diagram.Drawing(
        scene =
            MapScene(
                land = land,
                parts = layers.flatMap { it.parts },
                items = layers.flatMap { it.items },
                start = start,
                coordinates = coordinates,
            ),
        description =
            if (texts.isEmpty()) {
                words.getString(R.string.diagram_map)
            } else {
                words
                    .getString(R.string.diagram_map_layers, texts)
            },
        legend = layers.flatMap { it.legend }.distinct(),
        notices =
            listOfNotNull(
                content.baseMap?.let { words.getString(R.string.diagram_outlines, it) },
                others.takeIf { it.isNotEmpty() }?.let {
                    words.getString(R.string.diagram_other_layers, it.joinToString())
                },
            ) + files.notices + layers.mapNotNull { it.notice },
    )
}
