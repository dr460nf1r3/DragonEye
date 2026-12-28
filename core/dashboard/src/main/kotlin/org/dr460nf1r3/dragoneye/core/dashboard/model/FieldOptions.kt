package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** Null means that the dashboard does not set the option, so an override only has the options that it changes. */
@Serializable
public data class FieldOptions(
    val unit: String? = null,
    val decimals: Int? = null,
    val min: Double? = null,
    val max: Double? = null,
    val thresholds: Thresholds? = null,
    val mappings: List<ValueMapping>? = null,
    val displayName: String? = null,
    val noValue: String? = null,
    val color: FieldColor? = null,
    val graph: GraphStyle? = null,
    val points: PointStyle? = null,
    val cell: CellStyle? = null,
    val visibility: FieldVisibility? = null,
    /** The limits come from the values of this field and not from those of all fields. */
    val hasOwnRange: Boolean? = null,
    val links: List<DataLink>? = null,
)
