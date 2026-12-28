package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.stepWith

// A number can also be a text with a variable.
@Serializable
internal data class Histogram(
    val bucketSize: JsonPrimitive? = null,
    val bucketOffset: JsonPrimitive? = null,
    @SerialName("combine")
    val isCombined: Boolean = false,
)

/**
 * Counts the values of all number fields. The transformation does not use the bucket count of its editor.
 * Ported from packages/grafana-data/src/transformations/transformers/histogram.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal val HISTOGRAM =
    stepWith<Histogram> { frames, _ -> listOfNotNull(histogramOf(frames, read())?.asFrame()) }

private fun HistogramFields.asFrame() =
    Frame(refId = "histogram", name = null, fields = listOf(xMin, xMax) + counts, type = Frame.Type.HISTOGRAM)

private fun Histogram.read() =
    HistogramOptions(
        bucketSize = bucketSize?.let { leadingNumber(it.content) },
        bucketOffset = bucketOffset?.let { leadingNumber(it.content) } ?: 0.0,
        isCombined = isCombined,
    )
