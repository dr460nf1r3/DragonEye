package org.dr460nf1r3.dragoneye.core.dashboard.variables

import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Globals
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Interpolation
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.TextBudget
import org.dr460nf1r3.dragoneye.core.dashboard.isStackWide
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableProblem
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.regex.StepBudget
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.model.then
import javax.inject.Inject

/** Finds the options and the value of each variable, after the variables that its query uses. */
internal class VariableResolution
    @Inject
    constructor(
        private val offers: VariableOffers,
        private val filters: FilterValues,
        private val logger: Logger,
    ) {
        /**
         * Gives all variables again each time that one of them has its options. The others are marked as loading. A
         * result has the order of [variables], which is the order in which the user sees them.
         */
        fun steps(
            variables: List<Variable>,
            scope: Scope,
        ): Flow<Outcome<List<ResolvedVariable>>> =
            channelFlow {
                val loaded = Channel<Outcome<ResolvedVariable>>(Channel.UNLIMITED)
                val steps = variables.loadOrder()
                load(steps, scope, loaded)
                val found = mutableMapOf<String, ResolvedVariable>()
                send(Outcome.Success(variables.map { provisional(it, scope.kept) }))
                var missing = steps.size
                while (missing > 0) {
                    when (val outcome = loaded.receive()) {
                        is Outcome.Failure -> {
                            coroutineContext.cancelChildren()
                            missing = 0
                            send(outcome)
                        }

                        is Outcome.Success -> {
                            missing -= 1
                            found[outcome.value.variable.name] = outcome.value
                            send(Outcome.Success(variables.map { found[it.name] ?: provisional(it, scope.kept) }))
                        }
                    }
                }
            }

        private fun ProducerScope<*>.load(
            steps: List<LoadStep>,
            scope: Scope,
            loaded: Channel<Outcome<ResolvedVariable>>,
        ) {
            val loads = mutableMapOf<String, Deferred<Outcome<ResolvedVariable>>>()
            steps.forEach { step ->
                val before = step.waitsFor.map(loads::getValue)
                loads[step.variable.name] =
                    async {
                        val used = before.awaitAll().filterIsInstance<Outcome.Success<ResolvedVariable>>()
                        keepOrResolve(step, used.map { it.value }, scope)
                            .also { loaded.send(it) }
                    }
            }
        }

        private suspend fun keepOrResolve(
            step: LoadStep,
            used: List<ResolvedVariable>,
            scope: Scope,
        ): Outcome<ResolvedVariable> {
            val visible = used.around(scope.outer)
            val byName = visible.associateBy { it.variable.name }
            val names = visible.map { it.variable }.withInnerNames(step.variable.usedNames())
            val kept = scope.kept.find(step.variable, names.associateWith(byName::get))
            val found =
                kept?.let { Outcome.Success(it) }
                    ?: resolve(step.variable, Interpolation(visible, scope.globals, budget = scope.budget), scope)
            return found.then { Outcome.Success(it.withoutDoubles().checkedFor(visible).withCycle(step.cycle)) }
        }

        private suspend fun resolve(
            variable: Variable,
            values: Interpolation,
            scope: Scope,
        ): Outcome<ResolvedVariable> {
            val wanted = scope.kept.wantedFor(variable)
            return when (variable) {
                is Variable.Textbox -> {
                    Outcome.Success(typed(variable, wanted))
                }

                is Variable.Filters -> {
                    Outcome.Success(
                        filters.resolve(
                            variable = variable,
                            wanted = scope.kept.choiceOf(variable) ?: variable.saved,
                            values = values,
                            dashboard = scope.dashboard,
                        ),
                    )
                }

                is Variable.Query,
                is Variable.Custom,
                is Variable.Constant,
                is Variable.Interval,
                is Variable.DataSource,
                is Variable.Switch,
                is Variable.Unsupported,
                -> {
                    offered(variable = variable, values = values, wanted = wanted, scope = scope)
                }
            }
        }

        private suspend fun offered(
            variable: Variable,
            values: Interpolation,
            wanted: VariableValue?,
            scope: Scope,
        ): Outcome<ResolvedVariable> =
            when (val found = offers.find(variable, values, scope)) {
                is Outcome.Success -> {
                    val offer = found.value
                    val given = scope.kept.firstChoice(variable.name)
                    val value = given?.let { offer.accept(variable, it) } ?: offer.choose(variable, wanted)
                    val resolved = ResolvedVariable(variable, offer.options, value)
                    Outcome.Success(offer.problem?.let { unchanged(variable, wanted, it) } ?: resolved)
                }

                is Outcome.Failure -> {
                    if (found.error.isStackWide) {
                        found
                    } else {
                        Outcome.Success(unchanged(variable, wanted, VariableProblem.Failed(found.error)))
                    }
                }
            }

        private fun typed(
            variable: Variable.Textbox,
            wanted: VariableValue?,
        ) = ResolvedVariable(
            variable,
            emptyList(),
            wanted?.let(variable::meaningOf) ?: VariableValue.Chosen(listOf(optionOf(""))),
        )

        // Without its options, the value cannot be checked. The panels can still have data for it.
        private fun unchanged(
            variable: Variable,
            wanted: VariableValue?,
            problem: VariableProblem,
        ): ResolvedVariable {
            logger.warn("The options of the variable ${variable.name} are not available, so it keeps its value")
            val value = wanted?.let(variable::meaningOf) ?: VariableValue.Chosen(emptyList())
            return ResolvedVariable(
                variable = variable,
                options = value.chosenOptions(),
                value = value,
                problem = problem,
            )
        }

        /** What the values depend on. The [globals] have the macros of the data source. */
        data class Scope(
            val profile: Profile,
            val dashboard: Dashboard,
            val range: TimeRange,
            val globals: Globals,
            val kept: KeptVariables,
            /** The variables of the sections around this one, and of the dashboard. */
            val outer: List<ResolvedVariable> = emptyList(),
            /** The text in the search field of the user, for a query that searches. */
            val search: String = "",
            /** What the values of the variables can add to the options of the other ones. */
            val budget: TextBudget = TextBudget(),
            /** What the regular expressions of all variables and conditions can take. */
            val steps: StepBudget = StepBudget(),
        )
    }

// The query of the first variable of a cycle has an open reference, so its options are not the ones of the author.
private fun ResolvedVariable.withCycle(names: List<String>): ResolvedVariable =
    if (names.isEmpty()) this else copy(problem = VariableProblem.Failed(StackError.VariableCycle(names)))

/** A variable of a section hides an [outer] one with the same name. */
internal fun List<ResolvedVariable>.around(outer: List<ResolvedVariable>): List<ResolvedVariable> {
    val own = mapTo(mutableSetOf()) { it.variable.name }
    return this + outer.filterNot { it.variable.name in own }
}

/** The variables with the values that a repeat fixes for its copy. */
internal fun List<ResolvedVariable>.within(scope: VariableSelection): List<ResolvedVariable> =
    map { resolved -> scope.values[resolved.variable.name]?.let { resolved.copy(value = it) } ?: resolved }

internal fun VariableValue.chosenOptions() = (this as? VariableValue.Chosen)?.options.orEmpty()

/** What the user sees until the options of the [variable] are there. */
internal fun provisional(
    variable: Variable,
    kept: KeptVariables,
): ResolvedVariable {
    val earlier = kept.earlierOf(variable.name)
    val given = kept.choiceOf(variable.name)?.let(variable::meaningOf)
    val value = given ?: earlier?.value ?: variable.saved ?: VariableValue.Chosen(emptyList())
    return ResolvedVariable(
        variable = variable,
        options = earlier?.options ?: value.chosenOptions(),
        value = value,
        isLoading = true,
    ).withoutDoubles().checkedFor()
}

// A repeat makes one copy for each option, and the key of the copy has the value. A list of the author, a link and a
// reference in an option can all give a value two times.
private fun ResolvedVariable.withoutDoubles(): ResolvedVariable {
    val chosen = (value as? VariableValue.Chosen)?.run { options.distinctBy { it.value } }
    return copy(
        options = options.distinctBy { it.value },
        value = chosen?.let(VariableValue::Chosen) ?: value,
    )
}
