package org.dr460nf1r3.dragoneye.core.surface

import kotlinx.serialization.Serializable

/** What a stat panel shows, as text. The [values] are at most [MAX_VALUES], because a widget has no space for more. */
@Serializable
public data class StatValues(
    val title: String,
    val values: List<StatValue>,
) {
    public companion object {
        public const val MAX_VALUES: Int = 4
    }
}
