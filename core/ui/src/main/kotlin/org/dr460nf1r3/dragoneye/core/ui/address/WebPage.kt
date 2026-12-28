package org.dr460nf1r3.dragoneye.core.ui.address

import android.icu.text.IDNA

private const val ASCII_END = 127

// Android sends a link to the browser through a buffer of a fixed size, and a larger one ends the app.
private const val LONGEST_ADDRESS = 2_048

// The host ends at the first of these signs, and the text before the last @ is a name for a login. The letters of the
// scheme are here in both cases, because Android also takes a \u017F for an "s" if it ignores the case.
private val PAGE =
    Regex("""([hH][tT][tT][pP][sS]?)://([^/?#]*@)?(\[[0-9a-fA-F:.]+\]|[^/?#@:]+)((?::[0-9]{1,5})?(?:[/?#].*)?)""")

// A browser reads a backslash as a slash, and the user cannot see the others.
private val MISLEADING = Regex("""[\p{Z}\p{C}\\]""")
private val ASCII_HOST = Regex("""[a-z0-9._-]+|\[.+\]""")

/**
 * A page that a browser can open. The [address] has the [host] in ASCII, because each browser could change the
 * [writtenHost] in its own way and then lead to another server. Its scheme is in lower case, because Android finds no
 * browser for another one.
 */
internal data class WebPage(
    val address: String,
    val host: String,
    val writtenHost: String,
    val isEncrypted: Boolean,
) {
    val hasOtherLetters: Boolean get() = writtenHost.any { it.code > ASCII_END }
}

/** Whether a browser can open the address in this [text]. Another scheme can start any app of the phone. */
public fun isWebAddress(text: String): Boolean = webPageAt(text) != null

/** The page at the address in this [text], or null if a browser cannot open it or could read it in another way. */
internal fun webPageAt(text: String): WebPage? {
    val parts = text.takeIf { it.length <= LONGEST_ADDRESS }?.let(PAGE::matchEntire)?.groupValues
    val host = parts?.let { (_, _, _, written) -> asciiOf(written) }
    if (host == null || MISLEADING.containsMatchIn(text)) return null
    val (_, writtenScheme, login, written, rest) = parts
    val scheme = writtenScheme.lowercase()
    return WebPage(
        address = "$scheme://$login$host$rest",
        host = host,
        writtenHost = written,
        isEncrypted = scheme == "https",
    )
}

private fun asciiOf(host: String): String? {
    val ascii = if (host.all { it.code <= ASCII_END }) host else encoded(host)
    return ascii.orEmpty().lowercase().takeIf(ASCII_HOST::matches)
}

// Without the transition of the old standard, as in the browsers. With it, ß leads to the same host as ss.
private fun encoded(host: String): String? {
    val info = IDNA.Info()
    val name = IDNA.getUTS46Instance(IDNA.NONTRANSITIONAL_TO_ASCII).nameToASCII(host, StringBuilder(), info)
    return name.toString().takeUnless { info.hasErrors() }
}
