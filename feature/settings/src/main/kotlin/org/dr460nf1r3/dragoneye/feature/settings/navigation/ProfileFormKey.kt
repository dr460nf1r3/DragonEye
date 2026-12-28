package org.dr460nf1r3.dragoneye.feature.settings.navigation

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.ui.navigation.OwnerlessKey

/**
 * Opens the form for the profile with this [id], or for a new profile if it is null. The first profile is the last page
 * of the onboarding.
 */
@Serializable
data class ProfileFormKey(
    val id: String?,
    val isOnboarding: Boolean = false,
) : OwnerlessKey
