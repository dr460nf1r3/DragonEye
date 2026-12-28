package org.dr460nf1r3.dragoneye.core.chart.format

import org.dr460nf1r3.dragoneye.core.ui.status.Severity

private const val HEX = 16
private const val SHORT_HEX_DIGITS = 3
private const val RGB_HEX_DIGITS = 6
private const val RGBA_HEX_DIGITS = 8
private const val CHANNELS = 3
private const val MAX_CHANNEL = 255
private const val MIN_SATURATION = 0.15
private const val SECTOR = 60.0
private const val FULL_CIRCLE = 360.0

private val SHADE = Regex("^(super-light|light|semi-dark|dark)-")
private val HEX_COLOR = Regex("^#([0-9a-fA-F]+)$")
private val RGB_COLOR = Regex("""^rgba?\( *([0-9]{1,3}) *, *([0-9]{1,3}) *, *([0-9]{1,3}) *[,)].*$""")
private val NAMED_HUES =
    mapOf("red" to 0.0, "orange" to 30.0, "yellow" to 52.0, "green" to 120.0, "blue" to 215.0, "purple" to 280.0)

private val WARNING_HUES = 20.0..<70.0
private val OK_HUES = 70.0..<170.0
private val INFO_HUES = 170.0..<330.0

/** The hue of a Grafana colour in degrees, or null if it is a grey or not a colour. */
internal fun hueOf(color: String): Double? =
    NAMED_HUES[color.replace(SHADE, "")]
        ?: (hexChannels(color) ?: rgbChannels(color))?.takeIf { rgb -> rgb.all { it <= MAX_CHANNEL } }?.hue()

/** The app draws the colours of the theme, so a colour of the dashboard only decides which meaning a value has. */
internal fun severityOf(color: String): Severity =
    when (hueOf(color)) {
        null -> Severity.NEUTRAL
        in WARNING_HUES -> Severity.WARNING
        in OK_HUES -> Severity.OK
        in INFO_HUES -> Severity.INFO
        else -> Severity.CRITICAL
    }

private fun hexChannels(color: String): List<Int>? {
    val digits = HEX_COLOR.find(color)?.run { groupValues.last() }.orEmpty()
    return when (digits.length) {
        SHORT_HEX_DIGITS -> digits.map { "$it$it".toInt(HEX) }
        RGB_HEX_DIGITS, RGBA_HEX_DIGITS -> digits.chunked(2).take(CHANNELS).map { it.toInt(HEX) }
        else -> null
    }
}

private fun rgbChannels(color: String): List<Int>? =
    RGB_COLOR.find(color)?.run { groupValues.drop(1).map(String::toInt) }

private fun List<Int>.hue(): Double? {
    val (red, green, blue) = this
    val highest = max()
    val chroma = (highest - min()).toDouble()
    val sector =
        when (highest) {
            red -> (green - blue) / chroma
            green -> (blue - red) / chroma + 2
            else -> (red - green) / chroma + 2 + 2
        }
    return if (chroma <= highest * MIN_SATURATION) null else (sector * SECTOR + FULL_CIRCLE) % FULL_CIRCLE
}
