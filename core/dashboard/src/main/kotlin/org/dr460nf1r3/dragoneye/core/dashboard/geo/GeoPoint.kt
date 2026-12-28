package org.dr460nf1r3.dragoneye.core.dashboard.geo

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue

/** A place on the earth in degrees. */
@Serializable
public data class GeoPoint(
    val longitude: Double,
    val latitude: Double,
)

/** Null if one of the values is not a finite number. */
public fun pointOf(
    longitude: CellValue?,
    latitude: CellValue?,
): GeoPoint? {
    val (x, y) = listOf(longitude, latitude).map { cell -> (cell as? CellValue.Number)?.run { value } }
    val isPlace = x?.isFinite() == true && y?.isFinite() == true
    return if (isPlace) GeoPoint(longitude = x, latitude = y) else null
}
