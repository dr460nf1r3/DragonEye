package org.dr460nf1r3.dragoneye.core.model

// Android sends a link to the browser through a buffer of a fixed size, and a larger one ends the app.
private const val LONGEST_ADDRESS = 2_048

// The letters are here in both cases, because Android also takes a \u017F for an "s" if it ignores the case.
private val WEB_ADDRESS = Regex("^[hH][tT][tT][pP][sS]?://.+")

/** Whether the [address] is a web page that can open. Another scheme can start any app of the phone. */
public fun isWebAddress(address: String): Boolean = address.length <= LONGEST_ADDRESS && WEB_ADDRESS.matches(address)
