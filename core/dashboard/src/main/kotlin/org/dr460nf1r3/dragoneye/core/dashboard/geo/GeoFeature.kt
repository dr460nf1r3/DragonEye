package org.dr460nf1r3.dragoneye.core.dashboard.geo

import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue

/** One thing of a GeoJSON file, for example a country. */
public data class GeoFeature(
    val id: String?,
    val shape: GeoShape,
    val properties: Map<String, CellValue>,
)
