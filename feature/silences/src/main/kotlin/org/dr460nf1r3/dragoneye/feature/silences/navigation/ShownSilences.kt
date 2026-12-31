package org.dr460nf1r3.dragoneye.feature.silences.navigation

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.ui.navigation.ScreenContent

/** The list of the silences. */
@Immutable
data class ShownSilences(
    /** The list also shows pending and expired ones. */
    val active: Int,
) : ScreenContent
