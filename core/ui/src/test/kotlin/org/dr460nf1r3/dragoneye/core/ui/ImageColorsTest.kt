package org.dr460nf1r3.dragoneye.core.ui

import org.dr460nf1r3.dragoneye.core.model.ThemeColors
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.imageColors
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The annotation of `testing:screens`, which reaches a test only through the service file of Robolectric. */
@RunWith(RobolectricTestRunner::class)
class ImageColorsTest {
    @Test
    @DocumentationImage
    fun `an image of the documentation has the colours of DragonEye`() {
        assertEquals(ThemeColors.BRAND, imageColors())
    }

    @Test
    fun `any other image has the colours of the wallpaper`() {
        assertEquals(ThemeColors.WALLPAPER, imageColors())
    }
}
