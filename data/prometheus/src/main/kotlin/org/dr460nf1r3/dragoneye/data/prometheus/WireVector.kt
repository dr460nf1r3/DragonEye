package org.dr460nf1r3.dragoneye.data.prometheus

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import java.time.Instant

/** The part `data` of an instant query with a sample for each series. */
@Serializable
internal data class WireVector(
    val result: List<Sample>,
) {
    @Serializable
    data class Sample(
        val metric: Map<String, String> = emptyMap(),
        /** The time and the value as text, because JSON has neither `NaN` nor `+Inf`. */
        private val value: JsonArray,
    ) {
        val time: Instant? get() = (value.firstOrNull() as? JsonPrimitive)?.doubleOrNull?.let(::timeOf)

        val number: Double
            get() = (value.getOrNull(1) as? JsonPrimitive)?.doubleOrNull ?: Double.NaN
    }
}
