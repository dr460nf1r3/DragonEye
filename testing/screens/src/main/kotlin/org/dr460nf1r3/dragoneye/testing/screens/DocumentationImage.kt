package org.dr460nf1r3.dragoneye.testing.screens

import org.dr460nf1r3.dragoneye.core.model.ThemeColors
import org.robolectric.config.ConfigurationRegistry

/**
 * A page of the user documentation shows the image of this test, so it has the colours of DragonEye (section 9.3 of the
 * specification). The test also needs qualifiers for the night, for example [PHONE_DARK], because Robolectric applies
 * them before the test starts.
 */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class DocumentationImage

/** The colours of the images in the running test: the ones of DragonEye for a [DocumentationImage]. */
fun imageColors(): ThemeColors = ConfigurationRegistry.get(ThemeColors::class.java)
