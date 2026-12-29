package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

private const val THEME = "__theme"

/**
 * The [text] with the colors of the theme, for example of `${__theme.colors.text.primary}`. Only the screen knows the
 * theme, so a resolved text still has these references. The [colorOf] gets the path after the name. A reference stays
 * if it gives null.
 */
public fun withThemeColors(
    text: String,
    colorOf: (String) -> String?,
): String =
    replaceReferences(text) { reference ->
        reference.path?.takeIf { reference.name == THEME }?.run { colorOf(this.text) }
    }
