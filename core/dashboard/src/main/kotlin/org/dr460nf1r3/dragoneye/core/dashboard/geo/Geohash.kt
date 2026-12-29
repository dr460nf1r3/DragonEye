package org.dr460nf1r3.dragoneye.core.dashboard.geo

private const val LETTERS = "0123456789bcdefghjkmnpqrstuvwxyz"
private val BITS = listOf(16, 8, 4, 2, 1)

/**
 * The middle of the area that a geohash names. Null if a letter is not part of the alphabet.
 * Ported from public/app/features/geo/format/geohash.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
public fun geohashPoint(text: String): GeoPoint? {
    val digits = text.lowercase().map(LETTERS::indexOf)
    if (digits.isEmpty() || digits.any { it < 0 }) return null
    val bits = digits.flatMap { digit -> BITS.map { digit and it != 0 } }
    val (longitudes, latitudes) = bits.withIndex().partition { it.index % 2 == 0 }
    return GeoPoint(
        longitude = middleOf(longitudes.map { it.value }, limit = 180.0),
        latitude = middleOf(latitudes.map { it.value }, limit = 90.0),
    )
}

private fun middleOf(
    upperHalves: List<Boolean>,
    limit: Double,
): Double {
    val (start, end) =
        upperHalves.fold(-limit to limit) { (start, end), isUpper ->
            val middle = (start + end) / 2
            if (isUpper) middle to end else start to middle
        }
    return (start + end) / 2
}
