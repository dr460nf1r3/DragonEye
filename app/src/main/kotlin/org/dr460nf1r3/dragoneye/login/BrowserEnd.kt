package org.dr460nf1r3.dragoneye.login

internal sealed interface BrowserEnd {
    data class Redirect(
        val address: String,
    ) : BrowserEnd

    data object Closed : BrowserEnd

    /** The phone has no browser. */
    data object Missing : BrowserEnd
}
