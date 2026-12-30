package org.dr460nf1r3.dragoneye.core.query.completion

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.then
import org.dr460nf1r3.dragoneye.core.query.completion.Completion.Kind

private const val MAX_HISTORY = 10

internal fun nothingAt(request: CompletionRequest): CompletionList =
    CompletionList(start = request.cursor, end = request.cursor, entries = emptyList())

/** The [known] entries need no request, so they are also there if the stack did not give its [names]. */
internal fun completionList(
    typed: TypedText,
    known: List<Completion>,
    names: Outcome<List<Completion>>,
): CompletionList {
    val all = known + (names as? Outcome.Success)?.value.orEmpty()
    val (first, later) =
        all
            .filter { it.label.contains(typed.text, ignoreCase = true) }
            .partition { it.label.startsWith(typed.text, ignoreCase = true) }
    return CompletionList(
        start = typed.start,
        end = typed.end,
        entries = first + later,
        error = (names as? Outcome.Failure)?.error,
    )
}

internal inline fun Outcome<List<String>>.entries(
    create: (List<String>) -> List<Completion>,
): Outcome<List<Completion>> = then { Outcome.Success(create(it)) }

internal fun entry(
    kind: Kind,
    text: String,
    documentation: String = "",
): Completion = Completion(kind = kind, label = text, insertion = text, documentation = documentation)

internal fun historyEntries(history: List<String>): List<Completion> =
    history.take(MAX_HISTORY).map { entry(Kind.HISTORY, it) }

internal fun nameEntry(
    name: String,
    suffix: String,
): Completion {
    val text = if (isPlainName(name)) name else "\"${escaped(name)}\""
    return Completion(
        kind = Kind.LABEL_NAME,
        label = name,
        insertion = text + suffix,
        isOpen = suffix.isNotEmpty(),
    )
}

internal fun valueEntry(
    value: String,
    isQuoted: Boolean,
): Completion {
    val text = escaped(value)
    return Completion(kind = Kind.LABEL_VALUE, label = value, insertion = if (isQuoted) text else "\"$text\"")
}

/** Each line of the [file] has the name, the signature and the description of a function. */
internal fun functionsIn(file: String): List<Completion> {
    val table = Completion::class.java.getResource("/org/dr460nf1r3/dragoneye/core/query/$file")
    return checkNotNull(table) { "There are no functions" }.readText().trim().lines().map { line ->
        val (name, signature, description) = line.split("\t")
        Completion(
            kind = Kind.FUNCTION,
            label = name,
            insertion = name,
            detail = signature,
            documentation = description.replace(oldValue = "\\n", newValue = "\n"),
        )
    }
}
