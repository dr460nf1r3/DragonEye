package org.dr460nf1r3.dragoneye.data.prometheus

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import java.time.Instant
import kotlin.math.roundToLong

private const val MILLISECONDS_OF_A_SECOND = 1_000

/** The part `data` of a range query. */
@Serializable
internal data class WireMatrix(
    val result: List<Series>,
) {
    @Serializable
    data class Series(
        val metric: Map<String, String> = emptyMap(),
        /** Pairs of the time as a number and the value as text. */
        private val values: List<JsonArray>,
    ) {
        /** The value of each time. It has no sample that is not a number. */
        val samples: Map<Instant, Double>
            get() =
                buildMap {
                    this@Series.values.forEach { sample ->
                        val (time, value) =
                            List(2) { index ->
                                (sample.getOrNull(index) as? JsonPrimitive)?.doubleOrNull
                            }
                        if (time != null && value != null) put(timeOf(time), value)
                    }
                }
    }
}

/** Prometheus writes a time in seconds with a fraction. */
internal fun timeOf(seconds: Double): Instant = Instant.ofEpochMilli((seconds * MILLISECONDS_OF_A_SECOND).roundToLong())
