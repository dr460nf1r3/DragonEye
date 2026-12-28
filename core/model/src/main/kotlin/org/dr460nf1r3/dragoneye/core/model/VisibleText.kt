package org.dr460nf1r3.dragoneye.core.model

private const val CONTROL_SEQUENCE = """(?:\u001B\[|\u009B)[0-?]*[ -/]*[@-~]"""
private const val SYSTEM_COMMAND = """\u001B\][^\u0007\u001B]*(?:\u0007|\u001B\\)"""
private const val SHORT_SEQUENCE = """\u001B[ -/]*[0-Z\\^-~]"""
private val TERMINAL_CODE = Regex("$CONTROL_SEQUENCE|$SYSTEM_COMMAND|$SHORT_SEQUENCE")
private val HIDDEN =
    Regex("""[\p{Cc}\u061C\u200B\u200E\u200F\u2028-\u202E\u2060-\u2064\u2066-\u2069\uFEFF&&[^\n\r\t]]""")

/**
 * A text of a server that the user reads to find a fault, for example a line of a log. The codes for a terminal are
 * removed. A character that nobody sees or that turns the text is shown as its number, so it cannot hide or change
 * what the line says. [serverText] removes such characters, for a text that only has to be readable.
 */
public fun visibleText(text: String): String =
    text.replace(TERMINAL_CODE, "").replace(HIDDEN) { "\\u%04X".format(it.value.single().code) }
