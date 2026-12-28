package org.dr460nf1r3.dragoneye.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public enum class ThemeColors {
    /** The dynamic colours of Android. */
    @SerialName("wallpaper")
    WALLPAPER,

    /** The colours of the launcher icon. */
    @SerialName("brand")
    BRAND,
}
