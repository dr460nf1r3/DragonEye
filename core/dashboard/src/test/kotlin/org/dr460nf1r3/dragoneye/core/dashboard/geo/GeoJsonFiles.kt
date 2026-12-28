package org.dr460nf1r3.dragoneye.core.dashboard.geo

internal fun collection(vararg features: String): String =
    """{"type": "FeatureCollection", "features": [${features.joinToString()}]}"""

internal fun feature(
    geometry: String,
    properties: String = "null",
): String = """{"type": "Feature", "geometry": $geometry, "properties": $properties}"""
