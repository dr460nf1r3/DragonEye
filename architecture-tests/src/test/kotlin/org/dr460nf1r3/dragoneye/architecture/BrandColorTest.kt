package org.dr460nf1r3.dragoneye.architecture

import com.lemonappdev.konsist.api.Konsist
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/** The app and its documentation are one brand, so a new colour of one is a new colour of the other. */
class BrandColorTest {
    private val styles = File(Konsist.projectRootPath, "docs/src/styles/colors.css").readText()
    private val schemes =
        File(Konsist.projectRootPath, "core/ui/src/main/kotlin/org/dr460nf1r3/dragoneye/core/ui/theme/BrandColors.kt")
            .readText()

    @Test
    fun `the main colour of the dark theme is the amber of the documentation`() {
        val amber = styles.substringBefore(LIGHT).colorOf("--sl-color-accent-high: #")
        assertEquals("Use the colour of colors.css", amber, schemes.primaryOf("BrandDark"))
    }

    @Test
    fun `the main colour of the light theme is the dark orange of the documentation`() {
        val orange = styles.substringAfter(LIGHT).colorOf("--sl-color-accent: #")
        assertEquals("Use the colour of colors.css", orange, schemes.primaryOf("BrandLight"))
    }

    private fun String.primaryOf(scheme: String): String =
        substringAfter("val $scheme:", missingDelimiterValue = "").colorOf(" primary = Color(0xFF")

    private fun String.colorOf(name: String): String =
        substringAfter(name, missingDelimiterValue = "").take(HEX_DIGITS).lowercase().also {
            check(it.length == HEX_DIGITS) { "$name has no colour" }
        }

    private companion object {
        const val LIGHT = ":root[data-theme=\"light\"]"
        const val HEX_DIGITS = 6
    }
}
