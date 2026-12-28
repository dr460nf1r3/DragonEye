package org.dr460nf1r3.dragoneye.core.look

// Android goes from -1 to 1 and gives 0.5 for the medium and 1 for the high contrast of its settings.
private const val MEDIUM_FROM = 1f / 3
private const val HIGH_FROM = 2f / 3

/** The steps of the contrast in the system settings. */
public enum class ThemeContrast {
    STANDARD,
    MEDIUM,
    HIGH,
    ;

    public companion object {
        public fun fromSystem(systemValue: Float): ThemeContrast =
            when {
                systemValue >= HIGH_FROM -> HIGH
                systemValue >= MEDIUM_FROM -> MEDIUM
                else -> STANDARD
            }
    }
}
