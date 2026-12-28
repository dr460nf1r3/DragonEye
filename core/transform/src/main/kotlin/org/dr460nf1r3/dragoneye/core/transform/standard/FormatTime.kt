package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.transform.StepReader
import org.dr460nf1r3.dragoneye.core.transform.stepWith

/**
 * Writes the times of one field as texts.
 * Ported from packages/grafana-data/src/transformations/transformers/formatTime.ts of Grafana 13.4.0 (Apache-2.0).
 */
@Serializable
private data class TimeOptions(
    val timeField: String = "",
    val outputFormat: String = "",
    val timezone: String = "",
)

internal val FORMAT_TIME: StepReader =
    stepWith<TimeOptions> { frames, zones ->
        val nameOf = sourceNamesOf(frames)
        val format = TimeFormat(pattern = outputFormat, zone = zoneOf(timezone, zones))
        frames.map { frame ->
            frame.copy(
                fields = frame.fields.map { if (nameOf(it, frame) == timeField) it.asText(format, "") else it },
            )
        }
    }
