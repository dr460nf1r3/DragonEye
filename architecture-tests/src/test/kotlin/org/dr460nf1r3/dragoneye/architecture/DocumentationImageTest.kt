package org.dr460nf1r3.dragoneye.architecture

import com.lemonappdev.konsist.api.Konsist
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

private const val IMAGES = "docs/src/content/docs/images"
private const val SCHEME = "core/ui/src/main/kotlin/org/dr460nf1r3/dragoneye/core/ui/theme/BrandColors.kt"
private const val STEP = 4
private const val FULL = 0xFF

private const val DARKEST_LIGHT_IMAGE = 0.4
private const val LEAST_SHARE_OF_SURFACES = 0.1

private val SURFACE = Regex("""\bsurface(?:Dim|Container\w*)? = Color\(0xFF(\w{6})\)""")

/**
 * The user documentation shows the app in its dark theme with the colours of DragonEye (section 9.3). The median
 * pixel of a dark image has at most 0.27 of white, also with a large coloured card, and the one of a light image at
 * least 0.6. At least a fifth of a dark image is a surface of the scheme, also below the scrim of a sheet.
 */
class DocumentationImageTest {
    private val images =
        File(Konsist.projectRootPath, IMAGES)
            .walk()
            .filter { it.isFile }
            .sorted()
            .associate { it.relativeTo(File(Konsist.projectRootPath, IMAGES)).invariantSeparatorsPath to it.pixels() }

    private val Int.lightness: Double
        get() = listOf(16, 8, 0).sumOf { this shr it and FULL } / (3.0 * FULL)

    @Test
    fun `each image of the documentation is dark`() {
        assertTrue("The test found no image in $IMAGES", images.isNotEmpty())
        assertNoImage { pixels -> pixels.map { it.lightness }.sorted()[pixels.size / 2] > DARKEST_LIGHT_IMAGE }
    }

    @Test
    fun `each image of the documentation has the colours of DragonEye`() {
        val scheme = File(Konsist.projectRootPath, SCHEME).readText().substringAfter("val BrandDark:")
        val surfaces = SURFACE.findAll(scheme).map { it.groupValues[1].toInt(radix = 16) }.toSet()
        assertTrue("The test found no surface in $SCHEME", surfaces.isNotEmpty())

        assertNoImage(OTHER_SURFACES) { pixels ->
            pixels.count { it in surfaces } < pixels.size * LEAST_SHARE_OF_SURFACES
        }
    }

    private fun assertNoImage(
        exceptions: List<Regex> = emptyList(),
        isWrong: (IntArray) -> Boolean,
    ) {
        val wrong = images.filterValues(isWrong).keys.filterNot { name -> exceptions.any { it.matches(name) } }
        val correction =
            "Give the test of the image @DocumentationImage and qualifiers for the night, for example PHONE_DARK, " +
                "and record the image again. If the test has a dark image of the same state, link that one instead"
        assertEquals(correction, emptyList<String>(), wrong)
    }

    // The test keeps the pixels of all images, and a list of them needs five times the memory.
    private fun File.pixels(): IntArray = ImageIO.read(this).run { rows().flatMap { y -> pixelsOf(y) }.toIntArray() }

    private fun BufferedImage.rows() = 0 until height step STEP

    private fun BufferedImage.pixelsOf(y: Int) = (0 until width step STEP).map { x -> getRGB(x, y) and 0xFFFFFF }

    private companion object {
        /** The launcher draws a widget with the colours of the wallpaper, and the watch has its own black theme. */
        val OTHER_SURFACES =
            listOf(Regex("home-screen/(alerts|chart|old|stat)\\.png"), Regex("watch/.*-round\\.png"))
    }
}
