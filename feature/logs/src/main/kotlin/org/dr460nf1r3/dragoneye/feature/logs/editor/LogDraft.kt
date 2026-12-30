package org.dr460nf1r3.dragoneye.feature.logs.editor

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.logs.logql.BuilderQuery
import org.dr460nf1r3.dragoneye.core.logs.logql.QueryResult
import org.dr460nf1r3.dragoneye.core.logs.logql.resultOf
import org.dr460nf1r3.dragoneye.core.logs.logql.toBuilderQuery
import org.dr460nf1r3.dragoneye.feature.logs.editor.LogDraft.Mode
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogLink
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogSearch
import org.dr460nf1r3.dragoneye.feature.logs.navigation.RelatedSearch

/** The query of the editor. Both modes show the same [expression], so a change of the mode loses nothing. */
@Serializable
internal data class LogDraft(
    val expression: String = "",
    val window: TimeWindow = LogSearch.LAST_HOUR,
    val mode: Mode = Mode.BUILDER,
    /** Each change that does not come from the field of the code mode has another number. */
    val revision: Int = 0,
) {
    enum class Mode { BUILDER, CODE }

    companion object {
        fun forLink(link: LogLink?): LogDraft =
            when (link) {
                null -> LogDraft()
                is LogSearch -> LogDraft(window = link.window).replaced(link.expression)
                is RelatedSearch -> LogDraft(window = link.window)
            }
    }
}

/** Null if the builder cannot show the text. */
internal fun LogDraft.builder(): BuilderQuery? = expression.toBuilderQuery()

/** Loki decides about a text. The builder knows what Loki needs. */
internal fun LogDraft.isRunnable(): Boolean =
    when (mode) {
        Mode.BUILDER -> builder()?.isRunnable == true
        Mode.CODE -> expression.isNotBlank()
    }

/** Loki decides about a text that the app does not understand. */
internal fun LogDraft.canBeLive(): Boolean = isRunnable() && resultOf(expression) != QueryResult.NUMBERS

/** The user writes in the field, so the mode stays, also when the builder can show the text again. */
internal fun LogDraft.typed(text: String): LogDraft = copy(expression = text)

internal fun LogDraft.built(query: BuilderQuery): LogDraft = replaced(if (query == BuilderQuery()) "" else "$query")

/** A text from another place. The mode stays if it can show the text. */
internal fun LogDraft.replaced(text: String): LogDraft {
    val next = copy(expression = text, revision = revision + 1)
    return if (next.builder() == null) next.copy(mode = Mode.CODE) else next
}

internal fun LogDraft.switchedTo(mode: Mode): LogDraft =
    if (mode == Mode.BUILDER && builder() == null) this else copy(mode = mode)
