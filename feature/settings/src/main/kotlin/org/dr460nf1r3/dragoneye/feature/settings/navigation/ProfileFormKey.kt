package org.dr460nf1r3.dragoneye.feature.settings.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Opens the form for the profile with this [id], or for a new profile if it is null. */
@Serializable
data class ProfileFormKey(
    val id: String?,
) : NavKey
