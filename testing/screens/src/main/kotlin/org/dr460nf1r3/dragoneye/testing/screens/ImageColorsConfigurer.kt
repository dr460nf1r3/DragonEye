package org.dr460nf1r3.dragoneye.testing.screens

import org.dr460nf1r3.dragoneye.core.model.ThemeColors
import org.robolectric.pluginapi.config.Configurer
import java.lang.reflect.Method

/** Gives the annotation of a test to [imageColors]. Robolectric finds the class through `META-INF/services`. */
class ImageColorsConfigurer : Configurer<ThemeColors> {
    override fun getConfigClass(): Class<ThemeColors> = ThemeColors::class.java

    override fun defaultConfig(): ThemeColors = ThemeColors.WALLPAPER

    override fun getConfigFor(packageName: String): ThemeColors? = null

    override fun getConfigFor(testClass: Class<*>): ThemeColors? = null

    override fun getConfigFor(method: Method): ThemeColors? =
        ThemeColors.BRAND.takeIf { method.isAnnotationPresent(DocumentationImage::class.java) }

    override fun merge(
        parentConfig: ThemeColors,
        childConfig: ThemeColors,
    ): ThemeColors = childConfig
}
