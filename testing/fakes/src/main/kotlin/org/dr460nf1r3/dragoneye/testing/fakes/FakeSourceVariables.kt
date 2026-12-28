package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.dashboard.SourceVariables
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** Records the text of each query and gives the [answer] of the test for it. A filter is `text[label=value]`. */
class FakeSourceVariables(
    var answer: suspend (String) -> Outcome<List<String>> = { Outcome.Success(emptyList()) },
) : SourceVariables {
    val requests = mutableListOf<SourceVariables.Query>()
    val scopes = mutableListOf<SourceVariables.Scope>()
    val queries: List<String> get() = requests.map { it.text }

    /** The fields of each option, by its value. */
    var fields = emptyMap<String, Map<String, String>>()
    override var hasGroups = true
    override val operators = LabelFilter.Operator.entries

    override suspend fun options(
        profile: Profile,
        query: SourceVariables.Query,
    ): Outcome<List<VariableOption>> {
        requests += query
        return when (val outcome = answer(query.text)) {
            is Outcome.Failure -> outcome
            is Outcome.Success -> Outcome.Success(outcome.value.map(::optionOf))
        }
    }

    override suspend fun labels(
        profile: Profile,
        scope: SourceVariables.Scope,
    ): Outcome<List<String>> {
        scopes += scope
        return answer("labels")
    }

    override suspend fun values(
        profile: Profile,
        label: String,
        scope: SourceVariables.Scope,
    ): Outcome<List<String>> {
        scopes += scope
        return answer("values of $label")
    }

    /** A query with the text `broken` is not readable. */
    override fun filtered(
        expression: String,
        filters: List<LabelFilter>,
    ): String? = if ("broken" in expression) null else "$expression[${textOf(filters)}]"

    /** A label with the text `broken` is not possible. */
    override fun canHave(filter: LabelFilter): Boolean = "broken" !in filter.label

    override fun textOf(filters: List<LabelFilter>): String =
        filters.joinToString(",") { it.label + it.operator.sign + it.values.joinToString("|") }

    private fun optionOf(text: String) = VariableOption(text = text, value = text, fields = fields[text].orEmpty())
}
