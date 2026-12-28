package org.dr460nf1r3.dragoneye.core.dashboard.geo

import org.dr460nf1r3.dragoneye.core.dashboard.model.Field

/** A table with the places of names. The [fields] are its columns. */
public class Gazetteer(
    public val fields: List<Field>,
    private val places: List<GeoPoint?>,
    private val rows: Map<String, Int>,
) {
    /** The row of a name, which does not need the correct letter case. */
    public fun rowOf(name: String): Int? = rows[name] ?: rows[name.uppercase()]

    public fun placeOf(name: String): GeoPoint? = rowOf(name)?.let(places::get)
}
