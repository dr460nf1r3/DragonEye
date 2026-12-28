package org.dr460nf1r3.dragoneye.core.transform.feature

import org.dr460nf1r3.dragoneye.core.transform.standard.leadingNumber

private const val MIN_CHANNELS = 3
private const val ALPHA_SIGN = '/'

private const val NATIVE_NAMES = """
    aliceblue antiquewhite aqua aquamarine azure beige bisque black blanchedalmond blue blueviolet brown
    burlywood cadetblue chartreuse chocolate coral cornflowerblue cornsilk crimson cyan darkblue darkcyan
    darkgoldenrod darkgray darkgreen darkkhaki darkmagenta darkolivegreen darkorange darkorchid darkred
    darksalmon darkseagreen darkslateblue darkslategray darkturquoise darkviolet deeppink deepskyblue dimgray
    dodgerblue firebrick floralwhite forestgreen fuchsia gainsboro ghostwhite gold goldenrod gray green
    greenyellow honeydew hotpink indigo ivory khaki lavender lavenderblush lawngreen lemonchiffon lightblue
    lightcoral lightcyan lightgoldenrodyellow lightgrey lightgreen lightpink lightsalmon lightseagreen
    lightskyblue lightslategray lightsteelblue lightyellow lime limegreen linen magenta maroon mediumaquamarine
    mediumblue mediumorchid mediumpurple mediumseagreen mediumslateblue mediumspringgreen mediumturquoise
    mediumvioletred midnightblue mintcream mistyrose moccasin navajowhite navy oldlace olive olivedrab orange
    orangered orchid palegoldenrod palegreen paleturquoise palevioletred papayawhip peachpuff peru pink plum
    powderblue purple rebeccapurple red rosybrown royalblue saddlebrown salmon sandybrown seagreen seashell
    sienna silver skyblue slateblue slategray snow springgreen steelblue tan teal thistle tomato turquoise
    violet wheat white whitesmoke yellow yellowgreen
"""

private val SPACE = Regex("""[ \t\r\n]+""")
private val NATIVE = NATIVE_NAMES.trim().split(SPACE).toSet()
private val SHADES = Regex("(super-light-|light-|semi-dark-|dark-)?(red|orange|yellow|green|blue|purple)")
private val SPECIAL = setOf("transparent", "panel-bg", "text")
private val HEX = Regex("#[0-9a-fA-F]{3,}")
private val CHANNELS = Regex("""(?:rgb|hsl)a?\((.*)\)""")
private val SPACES =
    Regex("""color\([ \t\r\n]*(?:srgb|srgb-linear|display-p3|a98-rgb|prophoto-rgb|rec-2020)[ \t\r\n](.*)\)""")

/**
 * Whether Grafana can draw the color [text]. It skips another text, because it would leave the panel empty.
 * Ported from packages/grafana-data/src/themes/createVisualizationColors.ts and
 * packages/grafana-data/src/themes/colorManipulator.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun isColor(text: String): Boolean =
    text in SPECIAL || SHADES.matches(text) || text.lowercase() in NATIVE || HEX.matches(text) || hasChannels(text)

private fun hasChannels(text: String): Boolean {
    val separated = CHANNELS.matchEntire(text)?.run { groupValues.last().split(',') }
    val spaced =
        SPACES.matchEntire(text)?.run {
            groupValues
                .last()
                .replace(oldChar = ALPHA_SIGN, newChar = ' ')
                .trim()
                .split(SPACE)
        }
    val channels = separated ?: spaced.orEmpty()
    return channels.size >= MIN_CHANNELS && channels.all { leadingNumber(it) != null }
}
