package org.dr460nf1r3.dragoneye.core.dashboard.variables

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.dr460nf1r3.dragoneye.core.dashboard.CalculationThreads
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardCatalog
import org.dr460nf1r3.dragoneye.core.dashboard.SourceVariables
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Interpolation
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.QueryLanguage
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.ValueFormat
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.list
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.replaceOrNull
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.sources
import org.dr460nf1r3.dragoneye.core.dashboard.mapOrFail
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataSource
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableProblem
import org.dr460nf1r3.dragoneye.core.dashboard.regex.SlowRegexException
import org.dr460nf1r3.dragoneye.core.dashboard.regex.StepBudget
import org.dr460nf1r3.dragoneye.core.dashboard.time.AUTOMATIC_OPTION
import org.dr460nf1r3.dragoneye.core.dashboard.time.DEFAULT_SCRAPE_INTERVAL
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryInterval
import org.dr460nf1r3.dragoneye.core.dashboard.time.withAutomaticInterval
import org.dr460nf1r3.dragoneye.core.dashboard.variables.VariableResolution.Scope
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then
import javax.inject.Inject

/** The name that a query has for the text in the search field. */
internal const val SEARCH_FILTER = "__searchFilter"

private const val LOKI = "loki"
private const val DEFAULT_SOURCE = "default"

/** Finds the options of a variable. */
internal class VariableOffers
    @Inject
    constructor(
        private val catalog: DashboardCatalog,
        private val sources: Map<String, @JvmSuppressWildcards SourceVariables>,
        private val threads: CalculationThreads,
    ) {
        suspend fun find(
            variable: Variable,
            values: Interpolation,
            scope: Scope,
        ): Outcome<Offer> =
            when (variable) {
                is Variable.Query -> {
                    queried(variable, values, scope)
                }

                is Variable.DataSource -> {
                    sources(variable, values, scope)
                }

                is Variable.Custom -> {
                    offerOf(variable.options) { it.withValues(values) }
                }

                is Variable.Interval -> {
                    Outcome.Success(Offer(variable.offeredIntervals(scope)))
                }

                is Variable.Switch -> {
                    val off = optionOf(variable.offValue)
                    Outcome.Success(Offer(listOf(optionOf(variable.onValue), off), fallback = off))
                }

                is Variable.Constant -> {
                    offerOf(variable.savedOptions()) { option ->
                        values.replaceOrNull(option.value, ValueFormat.GLOB)?.let { listOf(optionOf(it)) }
                    }
                }

                is Variable.Textbox,
                is Variable.Filters,
                is Variable.Unsupported,
                -> {
                    Outcome.Success(Offer(variable.savedOptions()))
                }
            }

        private suspend fun queried(
            variable: Variable.Query,
            values: Interpolation,
            scope: Scope,
        ): Outcome<Offer> {
            val uids = values.sources(variable.sourceUid).distinct()
            val other = uids.firstNotNullOfOrNull { uid -> scope.dashboard.sourceTypes[uid]?.takeIf { it !in sources } }
            return when {
                other != null -> {
                    Outcome.Success(Offer(emptyList(), problem = VariableProblem.OtherSource(other)))
                }

                variable.query.isEmpty() && variable.queryFields.isEmpty() -> {
                    Outcome
                        .Success(offerOf(variable, emptyList()))
                }

                else -> {
                    answered(
                        variable = variable,
                        uids = uids,
                        values = values,
                        scope = scope,
                    )
                }
            }
        }

        // Grafana also shows the options of the other sources when one of them fails.
        private suspend fun answered(
            variable: Variable.Query,
            uids: List<String>,
            values: Interpolation,
            scope: Scope,
        ): Outcome<Offer> {
            val answers =
                coroutineScope {
                    val requests =
                        uids.map { uid ->
                            async { ask(source = uid, variable = variable, values = values, scope = scope) }
                        }
                    requests.awaitAll()
                }
            val found = answers.filterIsInstance<Outcome.Success<List<VariableOption>>>().flatMap { it.value }
            val failure = answers.firstNotNullOfOrNull { it as? Outcome.Failure }
            return if (found.isEmpty() && failure != null) {
                failure
            } else {
                filtered(variable.regex, values, scope.steps) { filter ->
                    offerOf(variable, filter?.optionsIn(found, variable.isTextFiltered) ?: found)
                }
            }
        }

        private suspend fun ask(
            source: String,
            variable: Variable.Query,
            values: Interpolation,
            scope: Scope,
        ): Outcome<List<VariableOption>> {
            val interval = scope.dashboard.scrapeIntervals[source] ?: DEFAULT_SCRAPE_INTERVAL
            val macros =
                mapOf(
                    "__interval" to interval,
                    "__interval_ms" to "${QueryInterval.millisecondsOf(interval)}",
                    SEARCH_FILTER to scope.search,
                )
            val all = values.with(macros)
            val type = scope.dashboard.sourceTypes[source]
            val language = if (type == LOKI) QueryLanguage.LOGQL else QueryLanguage.PROMQL
            val fields = variable.queryFields.toList()
            return (fields.map { it.second } + variable.query).mapOrFail { all.query(it, language) }.then { texts ->
                val query =
                    SourceVariables.Query(
                        source = source,
                        text = texts.last(),
                        fields = fields.zip(texts) { (name), text -> name to text }.toMap(),
                        range = scope.range,
                    )
                sources[type]?.options(scope.profile, query) ?: Outcome.Failure(StackError.NotFound)
            }
        }

        private suspend fun sources(
            variable: Variable.DataSource,
            values: Interpolation,
            scope: Scope,
        ): Outcome<Offer> =
            when (val all = catalog.dataSources(scope.profile)) {
                is Outcome.Failure -> {
                    all
                }

                is Outcome.Success -> {
                    filtered(variable.regex, values, scope.steps) { filter ->
                        val found =
                            all.value.filter { it.type == variable.sourceType && filter?.accepts(it.name) != false }
                        val default = (found.find { it.isDefault } ?: found.firstOrNull())?.toOption()
                        Offer(found.map { it.toOption() }, fallback = default, fallbackName = DEFAULT_SOURCE)
                    }
                }
            }

        private suspend fun filtered(
            regex: String?,
            values: Interpolation,
            steps: StepBudget,
            offer: (OptionFilter?) -> Offer,
        ): Outcome<Offer> {
            val text =
                values.replaceOrNull(regex.orEmpty(), ValueFormat.REGEX)
                    ?: return Outcome.Failure(StackError.TextTooLong)
            val filter = OptionFilter.parse(text, steps)
            return try {
                when {
                    text.isEmpty() -> Outcome.Success(offer(null))
                    filter == null -> Outcome.Failure(StackError.RegexRefused(text, isSlow = false))
                    else -> Outcome.Success(threads.stoppable { offer(filter) })
                }
            } catch (_: SlowRegexException) {
                Outcome.Failure(StackError.RegexRefused(text, isSlow = true))
            }
        }
    }

internal fun optionOf(text: String) = VariableOption(text = text, value = text)

private fun DataSource.toOption() = VariableOption(text = name, value = uid)

private fun offerOf(
    variable: Variable.Query,
    found: List<VariableOption>,
): Offer {
    val options = found.distinctBy { it.value }.inOrder(variable.sort)
    return Offer(variable.fixed?.let { options.withFixed(it, variable.sort) } ?: options)
}

private fun List<VariableOption>.withFixed(
    fixed: Variable.FixedOptions,
    sort: Variable.Sort,
): List<VariableOption> {
    val values = fixed.options.mapTo(mutableSetOf()) { it.value }
    val others = filterNot { it.value in values }
    return when (fixed.place) {
        Variable.FixedOptions.Place.BEFORE -> fixed.options + others
        Variable.FixedOptions.Place.AFTER -> others + fixed.options
        Variable.FixedOptions.Place.SORTED -> (others + fixed.options).inOrder(sort)
    }
}

// An option with a reference to a list gives one option for each value of the list.
private fun VariableOption.withValues(values: Interpolation): List<VariableOption>? {
    if (fields.isEmpty() && text == value) return values.list(value)?.map(::optionOf)
    val text = values.replaceOrNull(text, ValueFormat.TEXT)
    val value = values.replaceOrNull(value, ValueFormat.GLOB)
    val fields = fields.mapValues { values.replaceOrNull(it.value, ValueFormat.GLOB) }
    return if (text == null || value == null || null in fields.values) {
        null
    } else {
        listOf(VariableOption(text = text, value = value, fields = fields.mapValues { it.value.orEmpty() }))
    }
}

// Fails if the values of other variables make the options too long.
private fun offerOf(
    options: List<VariableOption>,
    withValues: (VariableOption) -> List<VariableOption>?,
): Outcome<Offer> {
    val found = options.map { withValues(it) ?: return Outcome.Failure(StackError.TextTooLong) }
    return Outcome.Success(Offer(found.flatten()))
}

private fun Variable.Interval.offeredIntervals(scope: Scope): List<VariableOption> {
    val given = scope.kept.choiceOf(name)?.chosenOptions() ?: savedOptions()
    val automatic = listOfNotNull(AUTOMATIC_OPTION.takeIf { automatic != null })
    return (automatic + options + given.map { it.withAutomaticInterval() }).distinctBy { it.value }
}

private fun Variable.savedOptions(): List<VariableOption> = saved?.chosenOptions().orEmpty()
