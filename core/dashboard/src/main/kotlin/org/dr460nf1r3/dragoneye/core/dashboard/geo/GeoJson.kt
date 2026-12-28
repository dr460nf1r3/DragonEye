package org.dr460nf1r3.dragoneye.core.dashboard.geo

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue

/** Null if the file is not a collection of features. A feature with a geometry of several types is left out. */
internal fun featuresOf(file: JsonElement): List<GeoFeature>? {
    val features = (file as? JsonObject)?.takeIf { it["type"].text == "FeatureCollection" }?.get("features")
    return (features as? JsonArray)?.mapNotNull { element ->
        val feature = element as? JsonObject
        val properties = (feature?.get("properties") as? JsonObject).orEmpty().mapValues { it.value.cell }
        shapeOf(feature?.get("geometry") as? JsonObject)
            ?.let { shape -> GeoFeature(id = feature?.get("id").text, shape = shape, properties = properties) }
    }
}

private fun shapeOf(geometry: JsonObject?): GeoShape? {
    val places = geometry?.get("coordinates") ?: return null
    return when (geometry["type"].text) {
        "Point" -> GeoShape.Points(listOfNotNull(pointOf(places)))
        "MultiPoint" -> GeoShape.Points(lineOf(places))
        "LineString" -> GeoShape.Lines(listOf(lineOf(places)))
        "MultiLineString" -> GeoShape.Lines(places.parts.map(::lineOf))
        "Polygon" -> GeoShape.Areas(listOf(places.parts.map(::lineOf)))
        "MultiPolygon" -> GeoShape.Areas(places.parts.map { area -> area.parts.map(::lineOf) })
        else -> null
    }
}

private fun lineOf(places: JsonElement): List<GeoPoint> = places.parts.mapNotNull(::pointOf)

private fun pointOf(place: JsonElement): GeoPoint? {
    val (longitude, latitude) =
        List(2) {
            (place.parts.getOrNull(it) as? JsonPrimitive)?.doubleOrNull?.takeIf(Double::isFinite)
        }
    return if (longitude == null || latitude == null) null else GeoPoint(longitude, latitude)
}

private val JsonElement.parts: List<JsonElement> get() = (this as? JsonArray).orEmpty()

internal val JsonElement?.text: String? get() = (this as? JsonPrimitive)?.contentOrNull

/** An array or an object has no value that a field can show. */
internal val JsonElement?.cell: CellValue
    get() {
        val value = this as? JsonPrimitive
        return when {
            value == null || value.contentOrNull == null -> CellValue.Missing
            value.isString -> CellValue.Text(value.content)
            value.booleanOrNull != null -> CellValue.Flag(value.content.toBoolean())
            else -> value.doubleOrNull?.let(CellValue::Number) ?: CellValue.Missing
        }
    }
