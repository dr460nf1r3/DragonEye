package org.dr460nf1r3.dragoneye.feature.settings.offline

import androidx.compose.runtime.Immutable

/** The data of all profiles for offline use. */
@Immutable
data class SavedData(
    val isOn: Boolean,
    /** The bytes on the phone. */
    val size: Long,
    /** The last order of the user to delete the data failed. */
    val hasDeletionFailed: Boolean = false,
    /** Data of a user who left is still on the phone. No screen shows it. */
    val isOldDataLeft: Boolean = false,
)
