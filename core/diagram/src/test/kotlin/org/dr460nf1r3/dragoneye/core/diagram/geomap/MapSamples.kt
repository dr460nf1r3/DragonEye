package org.dr460nf1r3.dragoneye.core.diagram.geomap

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dimension
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapFigure
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapLayer
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapStyle
import org.dr460nf1r3.dragoneye.core.diagram.fieldOf

internal const val COUNTRIES = "maps/countries.geojson"
internal const val COUNTRY_TABLE = "gazetteer/countries.json"

/** A square country with a lake in it, and a small one. */
internal val OUTLINES =
    """
    {"type": "FeatureCollection", "features": [
      {"type": "Feature", "id": "BIG", "properties": {"name": "Big", "people": 80},
        "geometry": {"type": "Polygon", "coordinates": [
          [[-20, -20], [40, -20], [40, 50], [-20, 50], [-20, -20]], [[0, 0], [10, 0], [10, 10], [0, 10], [0, 0]]]}},
      {"type": "Feature", "id": "SML", "properties": {"name": "Small", "people": 3},
        "geometry": {"type": "Polygon", "coordinates": [[[60, 0], [90, 0], [90, 30], [60, 30], [60, 0]]]}}]}
    """.trimIndent()

internal val PLACES =
    """
    [{"keys": ["FR"], "name": "France", "latitude": 46.2, "longitude": 2.2},
     {"key": "US", "name": "United States", "latitude": 37.1, "longitude": -95.712891}]
    """.trimIndent()

internal val LOAD =
    FieldOptions(unit = "percent", min = 40.0, max = 80.0, color = FieldColor(mode = "continuous-GrYlRd", fixed = null))

internal fun cities(refId: String = "A") =
    Frame(
        refId = refId,
        name = null,
        fields =
            listOf(
                fieldOf("city", listOf("Berlin", "Lima", "Tokyo")),
                fieldOf("latitude", 52.52, -12.05, 35.68),
                fieldOf("longitude", 13.4, -77.04, 139.69),
                fieldOf("load", Column.Numbers(listOf(40.0, 80.0, 60.0)), LOAD),
            ),
    )

internal val BY_LOAD =
    MapStyle(
        color = Dimension.Color(fixed = "blue", field = "load"),
        size = Dimension.Scale(fixed = 5f, min = 4f, max = 12f, field = "load"),
    )

internal fun markers(style: MapStyle = BY_LOAD) = MapLayer(name = "Cities", figure = MapFigure.Markers(style))
