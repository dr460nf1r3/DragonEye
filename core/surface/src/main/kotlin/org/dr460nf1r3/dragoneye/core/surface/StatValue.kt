package org.dr460nf1r3.dragoneye.core.surface

import kotlinx.serialization.Serializable

/** The [name] or the [text] is null if the panel does not show it, and the [meaning] if the value has no threshold. */
@Serializable
public data class StatValue(
    val name: String?,
    val text: String?,
    val meaning: Meaning?,
) {
    public enum class Meaning { OK, INFO, WARNING, CRITICAL, NEUTRAL }
}
