package org.dr460nf1r3.dragoneye.core.dashboard.variables

import kotlinx.coroutines.runInterruptible
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardCatalog
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Interpolation
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataSource
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.regex.SlowRegexException
import org.dr460nf1r3.dragoneye.core.dashboard.time.AUTOMATIC_OPTION
import org.dr460nf1r3.dragoneye.core.dashboard.time.DEFAULT_SCRAPE_INTERVAL
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryInterval
import org.dr460nf1r3.dragoneye.core.dashboard.time.withAutomaticInterval
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError

/** Finds the options of a variable. */
internal class VariableOffers(
    private val catalog: DashboardCatalog,
    private val profile: Profile,
    private val query: VariableQuery,
    private val scrapeIntervals: Map<String, String>,
) {
    suspend fun find(
        variable: Variable,
        values: Interpolation,
    ): Outcome<Offer> =
        when (variable) {
            is Variable.Query -> {
                queried(variable, values)
            }

            is Variable.DataSource -> {
                sources(variable, values)
            }

            is Variable.Custom -> {
                Outcome.Success(Offer(variable.options))
            }

            is Variable.Interval -> {
                Outcome.Success(Offer(variable.offeredIntervals()))
            }

            is Variable.Constant, is Variable.Textbox, is Variable.Unsupported -> {
                Outcome
                    .Success(Offer(variable.savedOptions()))
            }
        }

    private suspend fun queried(
        variable: Variable.Query,
        values: Interpolation,
    ): Outcome<Offer> =
        filtering(variable.regex, values) { filter ->
            val source = values.source(variable.sourceUid)
            val interval = scrapeIntervals[source] ?: DEFAULT_SCRAPE_INTERVAL
            val macros =
                mapOf("__interval" to interval, "__interval_ms" to "${QueryInterval.millisecondsOf(interval)}")
            val found = query.run(source, query = values.with(macros).expression(variable.query))
            found.map { texts ->
                val options = runInterruptible { texts.flatMap { filter?.optionsIn(it) ?: listOf(optionOf(it)) } }
                Offer(options.distinctBy { it.value }.inOrder(variable.sort))
            }
        }

    private suspend fun sources(
        variable: Variable.DataSource,
        values: Interpolation,
    ): Outcome<Offer> =
        filtering(variable.regex, values) { filter ->
            catalog.dataSources(profile).map { sources ->
                val found = sources.filter { it.type == variable.sourceType && filter?.accepts(it.name) != false }
                val default = found.find { it.isDefault } ?: found.firstOrNull()
                Offer(found.map { it.toOption() }, fallback = default?.toOption())
            }
        }

    private suspend fun filtering(
        regex: String?,
        values: Interpolation,
        offer: suspend (OptionFilter?) -> Outcome<Offer>,
    ): Outcome<Offer> {
        val text = regex?.let(values::regex).orEmpty()
        val filter = OptionFilter.parse(text)
        return try {
            if (filter == null && text.isNotEmpty()) {
                Outcome.Failure(StackError.RegexRefused(text, isSlow = false))
            } else {
                offer(filter.takeIf { text.isNotEmpty() })
            }
        } catch (_: SlowRegexException) {
            Outcome.Failure(StackError.RegexRefused(text, isSlow = true))
        }
    }
}

internal fun optionOf(text: String) = VariableOption(text = text, value = text)

private fun DataSource.toOption() = VariableOption(text = name, value = uid)

private fun Variable.Interval.offeredIntervals(): List<VariableOption> {
    val saved = savedOptions().map { it.withAutomaticInterval() }
    return (listOfNotNull(AUTOMATIC_OPTION.takeIf { automatic != null }) + options + saved).distinct()
}

private fun Variable.savedOptions(): List<VariableOption> = (saved as? VariableValue.Chosen)?.options.orEmpty()

private inline fun <T, R> Outcome<T>.map(change: (T) -> R): Outcome<R> =
    when (this) {
        is Outcome.Failure -> this
        is Outcome.Success -> Outcome.Success(change(value))
    }
