package org.dr460nf1r3.dragoneye.data.grafana

/** A query without data gives a frame without fields. */
internal fun FrameJson.hasFields(): Boolean = schema.fields.isNotEmpty()

/** Prometheus says for each frame if it is a vector, a matrix or a scalar. A query for a text has no number. */
internal fun FrameJson.isPrometheusSeries(): Boolean =
    schema.meta?.run { group("custom").text("resultType") } != null && hasNumber()

internal fun FrameJson.hasNumber(): Boolean = schema.fields.any { it.type == "number" }

/** The buckets of a native histogram already have their own counts. */
internal fun FrameJson.isNativeHistogram(): Boolean = schema.meta?.text("type") == "heatmap-cells"
