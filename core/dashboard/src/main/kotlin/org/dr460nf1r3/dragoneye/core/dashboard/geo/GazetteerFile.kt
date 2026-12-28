package org.dr460nf1r3.dragoneye.core.dashboard.geo

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.fields.cellAt
import org.dr460nf1r3.dragoneye.core.dashboard.fields.columnOf
import org.dr460nf1r3.dragoneye.core.dashboard.fields.plainText
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.ColumnType

private val KEYS = setOf("ID", "UID", "KEY", "CODE")
private val KEY_ENDS = listOf("_ID", "_CODE")

// The misspelled names are in files that Grafana accepts.
private val LATITUDES = setOf("LAT", "LATITUTE", "LATITUDE")
private val LONGITUDES = setOf("LON", "LNG", "LONG", "LONGITUE", "LONGITUDE")

/**
 * Null if the file has no table of places.
 * Ported from public/app/features/geo/gazetteer/gazetteer.ts,
 * public/app/features/geo/gazetteer/worldmap.ts and
 * public/app/features/geo/format/geojson.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun gazetteerOf(file: JsonElement): Gazetteer? {
    val features = featuresOf(file)
    val rows = (file as? JsonArray)?.map { it as? JsonObject ?: JsonObject(emptyMap()) }.orEmpty()
    return when {
        features != null -> gazetteerOf(tableOf(features), features.map { it.shape.middle })
        rows.isEmpty() -> null
        rows.first().isPlace -> worldmapOf(rows)
        else -> tableOf(rows).let { fields -> gazetteerOf(fields, placesOf(fields, rows.size)) }
    }
}

private val JsonObject.isPlace: Boolean
    get() = "latitude" in this && "longitude" in this && ("key" in this || "keys" in this)

private fun worldmapOf(rows: List<JsonObject>): Gazetteer {
    val names = rows.map { row -> (row["keys"] as? JsonArray).orEmpty().mapNotNull { it.text } }
    val places = placesOf(tableOf(rows), rows.size)
    val fields =
        listOf(
            "id" to Column.Texts(rows.zip(names) { row, keys -> row["key"].text ?: keys.firstOrNull() }),
            "name" to Column.Texts(rows.map { it["name"].text }),
            "lng" to Column.Numbers(places.map { it?.longitude }),
            "lat" to Column.Numbers(places.map { it?.latitude }),
        )
    val keys =
        rows.zip(names).flatMapIndexed { index, (row, more) ->
            (listOfNotNull(row["name"].text, row["key"].text) + more).map { it to index }
        }
    return Gazetteer(
        fields = fields.map { (name, column) -> fieldOf(name, column) },
        places = places,
        rows = rowsOf(keys),
    )
}

private fun gazetteerOf(
    fields: List<Field>,
    places: List<GeoPoint?>,
): Gazetteer {
    val named =
        fields.filter { field ->
            val name = field.name.uppercase()
            name in KEYS || KEY_ENDS.any(name::endsWith)
        }
    val keys = named.ifEmpty { listOfNotNull(fields.find { it.column is Column.Texts }) }
    val rows =
        keys.flatMap { field ->
            places.indices.mapNotNull { row ->
                field.column
                    .cellAt(row)
                    .plainText()
                    ?.let { it to row }
            }
        }
    return Gazetteer(fields = fields, places = places, rows = rowsOf(rows))
}

// The exact name wins over the one of another row in capital letters.
private fun rowsOf(keys: List<Pair<String, Int>>): Map<String, Int> =
    keys.associate { (name, row) -> name.uppercase() to row } + keys

private fun tableOf(features: List<GeoFeature>): List<Field> {
    val ids = features.map { feature -> feature.id?.let(CellValue::Text) ?: CellValue.Missing }
    val table = tableOf(features) { it.properties }
    val name = sequenceOf("id", "_id", "__id").first { wanted -> table.none { it.name == wanted } }
    val hasIds = ids.any { it != CellValue.Missing }
    return if (hasIds) listOf(fieldOf(name, columnOf(ids, ColumnType.STRING))) + table else table
}

@JvmName("tableOfRows")
private fun tableOf(rows: List<JsonObject>): List<Field> = tableOf(rows) { row -> row.mapValues { it.value.cell } }

private fun <T> tableOf(
    rows: List<T>,
    cellsOf: (T) -> Map<String, CellValue>,
): List<Field> {
    val table = rows.map(cellsOf)
    return table.flatMapTo(linkedSetOf()) { it.keys }.map { name ->
        val cells = table.map { it[name] ?: CellValue.Missing }
        fieldOf(name, columnOf(cells, typeOf(cells)))
    }
}

private fun typeOf(cells: List<CellValue>): ColumnType =
    when (
        cells
            .asSequence()
            .filter { it != CellValue.Missing }
            .map { it::class }
            .distinct()
            .singleOrNull()
    ) {
        CellValue.Number::class -> ColumnType.NUMBER
        CellValue.Flag::class -> ColumnType.BOOLEAN
        else -> ColumnType.STRING
    }

private fun placesOf(
    fields: List<Field>,
    rows: Int,
): List<GeoPoint?> {
    val hashes = fields.find { it.name.equals("geohash", ignoreCase = true) }?.column
    val latitudes = fields.findLast { it.name.uppercase() in LATITUDES }?.column
    val longitudes = fields.findLast { it.name.uppercase() in LONGITUDES }?.column
    return List(rows) { row ->
        if (hashes != null) {
            hashes.cellAt(row).plainText()?.let(::geohashPoint)
        } else {
            pointOf(longitude = longitudes?.cellAt(row), latitude = latitudes?.cellAt(row))
        }
    }
}

private fun fieldOf(
    name: String,
    column: Column,
) = Field(name = name, labels = emptyMap(), displayName = null, column = column)
