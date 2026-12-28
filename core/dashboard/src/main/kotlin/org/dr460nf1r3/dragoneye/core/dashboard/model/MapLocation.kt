package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** Which fields of the data have the place of a row. A field without a name is the first one that fits. */
@Serializable
public sealed interface MapLocation {
    /** The [gazetteer] is the address of the table with the places of names. Null is the one of the countries. */
    @Serializable
    public data class Automatic(
        val gazetteer: String? = null,
    ) : MapLocation

    @Serializable
    public data class Coordinates(
        val latitude: String? = null,
        val longitude: String? = null,
    ) : MapLocation

    @Serializable
    public data class Geohash(
        val field: String? = null,
    ) : MapLocation

    @Serializable
    public data class Lookup(
        val field: String? = null,
        val gazetteer: String? = null,
    ) : MapLocation
}
