package org.dr460nf1r3.dragoneye.core.dashboard.variables

// A name has a limit, so a text with many open names does not need a search to its end for each of them.
private val REFERENCE = Regex("""\$(?:([$&`'])|([0-9][0-9]?)|<([^>]{0,1000})>)""")

/** Replaces the first place or all places as `String.replace` of JavaScript does, with `$1`, `$&` or `$<name>`. */
public fun String.replacedBy(
    search: DashboardRegex,
    replacement: String,
): String {
    val places = search.findAll(this).take(if (search.isGlobal) Int.MAX_VALUE else 1)
    val result = StringBuilder()
    var end = 0
    places.forEach { place ->
        search.count(replacement.length)
        result.append(this, end, place.range.first).append(replacement.filledFrom(place, this, search::count))
        end = place.range.last + 1
    }
    return result.append(this, end, length).toString()
}

private fun String.filledFrom(
    place: RegexMatch,
    text: String,
    count: (Int) -> Unit,
): String =
    replace(REFERENCE) { reference ->
        val (sign, number, name) = reference.destructured
        val part =
            when {
                sign == "$" -> "$"
                sign == "&" -> place.value
                sign == "`" -> text.take(place.range.first)
                sign == "'" -> text.substring(place.range.last + 1)
                number.isNotEmpty() -> place.numbered(number) ?: reference.value
                place.named.isEmpty() -> reference.value
                else -> place.named[name].orEmpty()
            }
        part.also { count(it.length) }
    }

// Two digits are the number of one group if there are so many, and otherwise a group and a digit.
private fun RegexMatch.numbered(digits: String): String? {
    val numbers = 1..<groups.size
    return when {
        digits.toInt() in numbers -> {
            groups[digits.toInt()].orEmpty()
        }

        digits.length > 1 && digits.take(1).toInt() in numbers -> {
            groups[digits.take(1).toInt()].orEmpty() +
                digits.drop(1)
        }

        else -> {
            null
        }
    }
}
