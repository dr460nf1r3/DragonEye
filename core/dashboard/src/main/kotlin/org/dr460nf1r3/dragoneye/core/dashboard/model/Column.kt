package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** The values of a field. Null is a missing value, which is not the same as the number NaN. */
@Serializable
public sealed interface Column {
    @Serializable
    public data class Times(
        val epochMilliseconds: List<Long?>,
    ) : Column

    @Serializable
    public data class Numbers(
        val values: List<Double?>,
    ) : Column

    @Serializable
    public data class Texts(
        val values: List<String?>,
    ) : Column

    @Serializable
    public data class Booleans(
        val values: List<Boolean?>,
    ) : Column
}
