package org.dr460nf1r3.dragoneye.core.dashboard.variables

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardCatalog
import org.dr460nf1r3.dragoneye.core.dashboard.LabelQueries
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Globals
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Interpolation
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.referencesIn
import org.dr460nf1r3.dragoneye.core.dashboard.isStackWide
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableProblem
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import javax.inject.Inject

/** Finds the options and the value of each variable, after the variables that its query uses. */
internal class VariableResolution
    @Inject
    constructor(
        private val labels: LabelQueries,
        private val catalog: DashboardCatalog,
        private val logger: Logger,
    ) {
        /** The result has the order of [variables], which is the order in which the user sees them. */
        suspend fun resolve(
            variables: List<Variable>,
            scope: Scope,
        ): Outcome<List<ResolvedVariable>> {
            val resolved = mutableMapOf<String, ResolvedVariable>()
            val names = variables.mapTo(mutableSetOf()) { it.name }
            var error: StackError? = null
            while (error == null && resolved.size < names.size) {
                val next = nextOf(variables, resolved.keys)
                val outcomes = coroutineScope { next.map { async { keepOrResolve(it, resolved, scope) } }.awaitAll() }
                outcomes.forEach { outcome ->
                    when (outcome) {
                        is Outcome.Failure -> error = outcome.error
                        is Outcome.Success -> resolved[outcome.value.variable.name] = outcome.value
                    }
                }
            }
            return error?.let { Outcome.Failure(it) } ?: Outcome.Success(variables.map { resolved.getValue(it.name) })
        }

        private suspend fun keepOrResolve(
            variable: Variable,
            resolved: Map<String, ResolvedVariable>,
            scope: Scope,
        ): Outcome<ResolvedVariable> {
            val used = (usedBy(variable) - variable.name).associateWith(resolved::get)
            return scope.kept.find(variable, used)?.let { Outcome.Success(it) }
                ?: resolve(variable, Interpolation(resolved.values.toList(), scope.globals), scope)
        }

        // Two variables can use each other by mistake. The first one then has a query with an open reference.
        private fun nextOf(
            variables: List<Variable>,
            resolved: Set<String>,
        ): List<Variable> {
            val open = variables.filter { it.name !in resolved }
            val blocked = open.mapTo(mutableSetOf()) { it.name }
            return open.filter { (usedBy(it) - it.name).none(blocked::contains) }.ifEmpty { open.take(1) }
        }

        private fun usedBy(variable: Variable): Set<String> {
            val texts =
                when (variable) {
                    is Variable.Query -> listOf(variable.query, variable.sourceUid, variable.regex)

                    is Variable.DataSource -> listOf(variable.regex)

                    is Variable.Custom,
                    is Variable.Constant,
                    is Variable.Interval,
                    is Variable.Textbox,
                    is Variable.Unsupported,
                    -> emptyList()
                }
            return texts.filterNotNull().flatMap(::referencesIn).mapTo(mutableSetOf()) { it.name }
        }

        private suspend fun resolve(
            variable: Variable,
            values: Interpolation,
            scope: Scope,
        ): Outcome<ResolvedVariable> {
            val wanted = scope.selection.values[variable.name] ?: variable.saved
            if (variable is Variable.Textbox) return Outcome.Success(typed(variable, wanted))
            val query = VariableQuery(labels, scope.profile, scope.range)
            val offers =
                VariableOffers(
                    catalog = catalog,
                    profile = scope.profile,
                    query = query,
                    scrapeIntervals = scope.scrapeIntervals,
                )
            return when (val offer = offers.find(variable, values)) {
                is Outcome.Success -> {
                    val given = scope.kept.firstChoice(variable)
                    val value =
                        given?.let { offer.value.accept(variable, it) } ?: offer.value.choose(variable, wanted)
                    Outcome.Success(ResolvedVariable(variable, offer.value.options, value))
                }

                is Outcome.Failure -> {
                    if (offer.error.isStackWide) {
                        offer
                    } else {
                        Outcome
                            .Success(unchanged(variable, wanted, VariableProblem.Failed(offer.error)))
                    }
                }
            }
        }

        private fun typed(
            variable: Variable.Textbox,
            wanted: VariableValue?,
        ) = ResolvedVariable(variable, emptyList(), wanted ?: VariableValue.Chosen(listOf(optionOf(""))))

        // Without its options, the value cannot be checked. The panels can still have data for it.
        private fun unchanged(
            variable: Variable,
            wanted: VariableValue?,
            problem: VariableProblem,
        ): ResolvedVariable {
            logger.warn("The options of the variable ${variable.name} are not available, so it keeps its value")
            val value = wanted ?: VariableValue.Chosen(emptyList())
            return ResolvedVariable(
                variable = variable,
                options = (value as? VariableValue.Chosen)?.options.orEmpty(),
                value = value,
                problem = problem,
            )
        }

        /** What the values depend on. The [globals] have the macros of the data source. */
        data class Scope(
            val profile: Profile,
            val range: TimeRange,
            val selection: VariableSelection,
            val globals: Globals,
            val scrapeIntervals: Map<String, String>,
            val kept: KeptVariables,
        )
    }
