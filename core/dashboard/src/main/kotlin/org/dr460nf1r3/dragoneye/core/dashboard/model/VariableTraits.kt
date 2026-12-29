package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** What a variable has besides its value. */
@Serializable
public data class VariableTraits(
    val description: String? = null,
    /** Only for a variable that is not hidden. */
    val place: Place = Place.CHIP,
    /** False if an address never has the value. */
    val isInLinks: Boolean = true,
    /** True if the user can enter a value that is not an option. */
    val hasFreeInput: Boolean = true,
) {
    public enum class Place { CHIP, CHIP_WITHOUT_LABEL, MENU }
}
