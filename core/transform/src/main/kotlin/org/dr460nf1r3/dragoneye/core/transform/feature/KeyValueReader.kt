package org.dr460nf1r3.dragoneye.core.transform.feature

private const val ESCAPE = '\\'

/**
 * Finds pairs such as `a=b, "c": 'd'` in a text. A word without a value is a key with an empty value.
 * Ported from public/app/features/transformers/extractFields/fieldExtractors.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal class KeyValueReader(
    private val text: String,
) {
    private val pairs = LinkedHashMap<String, String>()
    private val word = StringBuilder()
    private var key = ""
    private var quote: Char? = null
    private var place = 0

    fun read(): Map<String, String> {
        while (place < text.length) {
            readNext()
            place++
        }
        if (key.isNotEmpty()) pairs[key] = word.toString()
        return pairs
    }

    private fun readNext() {
        if (text[place] == quote) {
            quote = null
            place++
        }
        val isEscaped = text.getOrNull(place) == ESCAPE
        if (isEscaped) place++
        val sign = text.getOrNull(place) ?: return
        if (isEscaped || quote != null) word.append(sign) else readSign(sign)
    }

    private fun readSign(sign: Char) {
        when (sign) {
            ':', '=' -> {
                startValue()
            }

            '"', '\'' -> {
                quote = sign
                endWord()
            }

            ' ', '\t', '\r', '\n' -> {
                endWord()
            }

            ',', ';', '&', '{', '}' -> {
                endPart()
            }

            else -> {
                word.append(sign)
                if (place == text.lastIndex && key.isEmpty()) endWord()
            }
        }
    }

    private fun startValue() {
        if (word.isEmpty()) return
        if (key.isNotEmpty()) pairs[key] = ""
        key = takeWord()
    }

    private fun endWord() {
        if (key.isEmpty() && word.isNotEmpty()) pairs[takeWord()] = ""
        endPart()
    }

    private fun endPart() {
        if (word.isEmpty()) return
        if (key.isEmpty()) {
            key = takeWord()
        } else {
            pairs[key] = takeWord()
            key = ""
        }
    }

    private fun takeWord(): String = word.toString().also { word.clear() }
}
