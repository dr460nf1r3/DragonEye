package org.dr460nf1r3.dragoneye.core.transform.feature

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Scale

private const val DEFAULT_BASE = 2
private const val DEFAULT_THRESHOLD = 1.0

/** How large the buckets of one axis are. The [value] is a size or a number of buckets, as the [mode] says. */
@Serializable
public data class HeatmapAxis(
    val mode: Mode? = null,
    /** A number. A size of the time axis can also be a duration, such as `10m`. */
    val value: String? = null,
    val scale: Distribution? = null,
) {
    @Serializable
    public enum class Mode {
        @SerialName("size")
        SIZE,

        @SerialName("count")
        COUNT,
    }

    /** The scale as a dashboard has it. */
    @Serializable
    public data class Distribution(
        val type: Type? = null,
        val log: Int? = null,
        val linearThreshold: Double? = null,
    ) {
        /** Null for an axis on which each bucket has the same height. */
        public fun toScale(): Scale? =
            when (type) {
                Type.LINEAR -> Scale.Linear
                Type.LOG -> Scale.Logarithmic(log ?: DEFAULT_BASE)
                Type.SYMLOG -> Scale.SymmetricLogarithmic(log ?: DEFAULT_BASE, linearThreshold ?: DEFAULT_THRESHOLD)
                Type.ORDINAL, null -> null
            }
    }

    @Serializable
    public enum class Type {
        @SerialName("linear")
        LINEAR,

        @SerialName("log")
        LOG,

        @SerialName("symlog")
        SYMLOG,

        @SerialName("ordinal")
        ORDINAL,
    }
}
