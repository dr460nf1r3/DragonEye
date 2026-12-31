package org.dr460nf1r3.dragoneye.core.assistant.suggest

import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.assistant.read.KIND_MEANING
import org.dr460nf1r3.dragoneye.core.assistant.read.NumberQuery
import org.dr460nf1r3.dragoneye.core.assistant.tool.LINE_SIGNS
import org.dr460nf1r3.dragoneye.core.assistant.tool.Meaning
import org.dr460nf1r3.dragoneye.core.assistant.tool.PreparedCall
import org.dr460nf1r3.dragoneye.core.assistant.tool.Tool
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.assistant.tool.fail
import org.dr460nf1r3.dragoneye.core.assistant.tool.freeText
import org.dr460nf1r3.dragoneye.core.logs.logql.QueryResult
import org.dr460nf1r3.dragoneye.core.logs.logql.resultOf
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.query.log.QueryLanguage
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog
import org.dr460nf1r3.dragoneye.core.query.log.QueryLogStore

internal class SuggestSavedQuery(
    private val queries: QueryLogStore,
    private val actions: SuggestedActions,
) : Tool<SuggestSavedQuery.Input>(
        ToolName.SUGGEST_SAVED_QUERY,
        Input.serializer(),
        "Suggests to save a query in the app with a name. A saved query with the same name is replaced. Run the " +
            "query first. It changes nothing until the user taps the button.",
    ) {
    override suspend fun prepare(
        profile: Profile,
        input: Input,
    ): PreparedCall {
        if (input.name.isBlank() || input.expression.isBlank()) fail("The name or the expression is empty.")
        freeText(name = "name", text = input.name)
        freeText(name = "expression", text = input.expression, permitted = LINE_SIGNS)
        val hasLines = input.language == QueryLanguage.LOGQL && resultOf(input.expression) != QueryResult.NUMBERS
        val query =
            QueryLog.Saved(
                name = input.name.trim(),
                expression = input.expression.trim(),
                mode = input.kind.mode.takeUnless { hasLines },
                language = input.language,
            )
        return PreparedCall(query.expression) {
            val saved = queries.log(profile.id).first().saved
            val before = saved.find { it.name == query.name }
            if (before == query) fail("The query is already saved with this name.")
            actions.suggest(profile, SuggestedAction.SaveQuery(query, before))
        }
    }

    @Serializable
    data class Input(
        @Meaning("A short name.")
        val name: String,
        val expression: String,
        val language: QueryLanguage,
        @Meaning(KIND_MEANING)
        val kind: NumberQuery.Kind = NumberQuery.Kind.RANGE,
    )
}
