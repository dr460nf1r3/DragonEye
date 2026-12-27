package org.dr460nf1r3.dragoneye.core.model

import kotlinx.serialization.Serializable

/** How the app looks. The file of the settings has the names of the values. */
@Serializable
public data class Appearance(
    val colors: ThemeColors = ThemeColors.WALLPAPER,
    val mode: ThemeMode = ThemeMode.SYSTEM,
)
