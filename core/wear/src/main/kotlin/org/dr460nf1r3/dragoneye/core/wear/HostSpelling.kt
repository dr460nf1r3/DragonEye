package org.dr460nf1r3.dragoneye.core.wear

import java.net.IDN

private val NAME = Regex("""[\p{L}\p{M}\p{N}_.-]+""")
private val ADDRESS_V6 = Regex("[0-9a-f:.]+")

/** The form in which two spellings of one [name] or address are equal. */
internal fun hostOf(name: String?): String {
    val plain = name.orEmpty().plain().trim('.')
    return addressOf(plain.removeSurrounding(prefix = "[", suffix = "]").substringBefore('%'))
        ?: plain.takeIf { it.isSurelyV4() }?.let(::addressV4Of)
        ?: plain.split('.').joinToString(".") { it.toAscii() }
}

private fun String.toAscii(): String =
    try {
        IDN.toASCII(this, IDN.ALLOW_UNASSIGNED)
    } catch (_: IllegalArgumentException) {
        this
    }

/** Each name in the text and its place. An underscore can be a part of a name or a mark of the text. */
internal fun namesIn(text: String): Sequence<Pair<String, IntRange>> =
    NAME.findAll(text).flatMap { found ->
        val whole = listOf(found.value to found.range)
        val parts = if ('_' in found.value) found.partsWithout('_') else emptyList()
        (whole + parts).map { (name, range) -> hostOf(name.trim('_', '-')) to range }
    }

private fun MatchResult.partsWithout(mark: Char): List<Pair<String, IntRange>> {
    var start = range.first
    return value.split(mark).map { part ->
        (part to start..<start + part.length).also { start += part.length + 1 }
    }
}

/** Each IPv6 address in the text, also with a port or a word before it. */
internal fun addressesIn(text: String): Sequence<String> =
    ADDRESS_V6.findAll(text).filter { ':' in it.value }.flatMap { found ->
        listOf(found.value, found.value.substringAfter(':'))
            .flatMap { listOf(it, it.substringBeforeLast(':')) }
            .mapNotNull { addressOf(it.withoutSingleColons()) }
    }

private fun String.withoutSingleColons(): String {
    val end = if (endsWith("::")) this else removeSuffix(":")
    return if (end.startsWith("::")) end else end.removePrefix(":")
}
