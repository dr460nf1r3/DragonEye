package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** The values of a field. Null is a missing value, which is not the same as the number NaN. */
@Serializable
public sealed interface Column {
    public val size: Int

    @Serializable
    public data class Times(
        val epochMilliseconds: List<Long?>,
    ) : Column {
        override val size: Int get() = epochMilliseconds.size
    }

    @Serializable
    public data class Numbers(
        val values: List<Double?>,
    ) : Column {
        override val size: Int get() = values.size
    }

    @Serializable
    public data class Texts(
        val values: List<String?>,
    ) : Column {
        override val size: Int get() = values.size
    }

    @Serializable
    public data class Booleans(
        val values: List<Boolean?>,
    ) : Column {
        override val size: Int get() = values.size
    }

    /** Each cell has frames of its own, for example the rows of a group. */
    @Serializable
    public data class Nested(
        val values: List<List<Frame>?>,
    ) : Column {
        override val size: Int get() = values.size
    }
}
