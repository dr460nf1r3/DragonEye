package org.dr460nf1r3.dragoneye.core.ui.status

import androidx.compose.ui.graphics.Color

/** The steps of one hue from dark to light that Material Color Utilities calculated. The name is the lightness. */
private data class Tones(
    val t10: Color,
    val t20: Color,
    val t30: Color,
    val t40: Color,
    val t80: Color,
    val t90: Color,
    val t95: Color,
    val t98: Color,
)

/**
 * The colours of one meaning for a contrast above the standard. A mark is also visible on the container of its meaning,
 * so the container stays pale on a light surface, although the ones of Material become dark there.
 */
internal class ContrastTones private constructor(
    private val tones: Tones,
) {
    val lightMedium: FixedColors
        get() = FixedColors(mark = tones.t40, onMark = Color.White, container = tones.t90, onContainer = tones.t20)

    val lightHigh: FixedColors
        get() = FixedColors(mark = tones.t30, onMark = Color.White, container = tones.t90, onContainer = tones.t10)

    val darkMedium: FixedColors
        get() = FixedColors(mark = tones.t80, onMark = tones.t10, container = tones.t30, onContainer = tones.t95)

    val darkHigh: FixedColors
        get() = FixedColors(mark = tones.t80, onMark = tones.t10, container = tones.t20, onContainer = tones.t98)

    companion object {
        val Green =
            ContrastTones(
                Tones(
                    t10 = Color(0xFF002106),
                    t20 = Color(0xFF003910),
                    t30 = Color(0xFF00531A),
                    t40 = Color(0xFF1B6D2C),
                    t80 = Color(0xFF88D98B),
                    t90 = Color(0xFFA3F6A5),
                    t95 = Color(0xFFC7FFC4),
                    t98 = Color(0xFFEBFFE6),
                ),
            )

        val Blue =
            ContrastTones(
                Tones(
                    t10 = Color(0xFF001E2E),
                    t20 = Color(0xFF00344D),
                    t30 = Color(0xFF004C6D),
                    t40 = Color(0xFF006590),
                    t80 = Color(0xFF88CEFF),
                    t90 = Color(0xFFC8E6FF),
                    t95 = Color(0xFFE5F2FF),
                    t98 = Color(0xFFF6FAFF),
                ),
            )

        val Amber =
            ContrastTones(
                Tones(
                    t10 = Color(0xFF251A00),
                    t20 = Color(0xFF3F2E00),
                    t30 = Color(0xFF633F00),
                    t40 = Color(0xFF785A00),
                    t80 = Color(0xFFF7BE26),
                    t90 = Color(0xFFFFDF9D),
                    t95 = Color(0xFFFFEFD3),
                    t98 = Color(0xFFFFF8F2),
                ),
            )

        val Red =
            ContrastTones(
                Tones(
                    t10 = Color(0xFF410002),
                    t20 = Color(0xFF690004),
                    t30 = Color(0xFF930009),
                    t40 = Color(0xFFBA1A1A),
                    t80 = Color(0xFFFFB4AB),
                    t90 = Color(0xFFFFDAD5),
                    t95 = Color(0xFFFFEDEA),
                    t98 = Color(0xFFFFF8F7),
                ),
            )
    }
}
