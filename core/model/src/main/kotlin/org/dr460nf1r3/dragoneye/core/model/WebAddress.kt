package org.dr460nf1r3.dragoneye.core.model

// Android sends a link to the browser through a buffer of a fixed size, and a larger one ends the app.
private const val LONGEST_ADDRESS = 2_048
private val WEB_ADDRESS = Regex("^https?://.+", RegexOption.IGNORE_CASE)

/** Whether the [address] is a web page that can open. Another scheme can start any app of the phone. */
public fun isWebAddress(address: String): Boolean = address.length <= LONGEST_ADDRESS && WEB_ADDRESS.matches(address)
