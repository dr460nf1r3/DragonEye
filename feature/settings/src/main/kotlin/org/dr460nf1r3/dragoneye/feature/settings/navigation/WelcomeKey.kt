package org.dr460nf1r3.dragoneye.feature.settings.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** The first page of the onboarding, which a user without a profile sees. */
@Serializable
data object WelcomeKey : NavKey
