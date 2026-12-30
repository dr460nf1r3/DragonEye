package org.dr460nf1r3.dragoneye.core.query.completion

import org.dr460nf1r3.dragoneye.core.logs.LogSource
import org.dr460nf1r3.dragoneye.core.logs.logql.LogqlPlace
import org.dr460nf1r3.dragoneye.core.logs.logql.placeIn
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/**
 * The entries for LogQL. A label that a parser adds is not in the list, because Loki finds it only if it reads the
 * lines.
 */
public class LogqlCompletion(
    private val logs: LogSource,
) : QueryCompletion {
    override suspend fun complete(
        profile: Profile,
        request: CompletionRequest,
    ): CompletionList {
        val place = placeIn(request.query, request.cursor) ?: return nothingAt(request)
        val names = labelsAt(place)?.let { logs.entriesFor(it, profile, request) } ?: Outcome.Success(emptyList())
        return completionList(typedText(request, place), known(place, request.history), names)
    }

    private fun known(
        place: LogqlPlace,
        history: List<String>,
    ): List<Completion> =
        when (place) {
            LogqlPlace.Empty -> historyEntries(history) + LogqlWords.functions
            LogqlPlace.Calculation -> LogqlWords.functions
            is LogqlPlace.AfterPipe -> LogqlWords.stages(place.isInFunction)
            is LogqlPlace.AfterStage -> LogqlWords.pipes(place.isInFunction)
            LogqlPlace.Range -> LogqlWords.durations
            LogqlPlace.Stream -> emptyList()
            is LogqlPlace.LabelNames, is LogqlPlace.LabelValues, is LogqlPlace.Grouping -> emptyList()
        }
}

private fun typedText(
    request: CompletionRequest,
    place: LogqlPlace,
): TypedText {
    val word = wordAt(request)
    val literal = (place as? LogqlPlace.LabelValues)?.literal
    return when {
        literal != null -> {
            stringAt(request = request, start = literal.first, end = literal.last + 1, hasOwnQuotes = true)
        }

        place is LogqlPlace.AfterStage -> {
            typedIn(request, start = place.start, end = word.end)
        }

        else -> {
            word
        }
    }
}
