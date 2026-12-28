package org.dr460nf1r3.dragoneye.core.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.execution.valuesFor
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Globals
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Interpolation
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.TextBudget
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.globalsOf
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.language
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.source
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.time.DashboardPeriods
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryPeriod
import org.dr460nf1r3.dragoneye.core.dashboard.time.invalidPeriod
import org.dr460nf1r3.dragoneye.core.dashboard.variables.FilterValues
import org.dr460nf1r3.dragoneye.core.dashboard.variables.KeptVariables
import org.dr460nf1r3.dragoneye.core.dashboard.variables.VariableOffers
import org.dr460nf1r3.dragoneye.core.dashboard.variables.VariableResolution
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.model.then
import javax.inject.Inject

internal class LiveVariableEditor
    @Inject
    constructor(
        private val offers: VariableOffers,
        private val filters: FilterValues,
        private val periods: DashboardPeriods,
        private val threads: CalculationThreads,
    ) : VariableEditor {
        override suspend fun search(
            view: DashboardView,
            variable: VariableKey,
            text: String,
        ): Outcome<List<VariableOption>> =
            threads.calculate {
                placeOf(view, variable).then { place ->
                    val scope =
                        VariableResolution.Scope(
                            profile = view.profile,
                            dashboard = view.resolved.dashboard,
                            range = place.range,
                            globals = place.globals,
                            kept = KeptVariables(earlier = null, VariableSelection(), view.window),
                            search = text,
                        )
                    offers.find(place.found.variable, place.values, scope).then { Outcome.Success(it.options) }
                }
            }

        override suspend fun labels(
            view: DashboardView,
            variable: VariableKey,
        ): Outcome<List<String>> =
            threads.calculate {
                filtersAt(view, variable).then { place ->
                    val used = place.filters.map { it.label }
                    val all =
                        place.variable.labels?.let { Outcome.Success(it) }
                            ?: place.source.labels(view.profile, place.scopeWith(place.filters))
                    all.then { labels -> Outcome.Success(labels.filterNot(used::contains)) }
                }
            }

        override suspend fun values(
            view: DashboardView,
            variable: VariableKey,
            label: String,
        ): Outcome<List<String>> =
            threads.calculate {
                filtersAt(view, variable).then { place ->
                    val others = place.filters.filterNot { it.label == label }
                    place.source.values(view.profile, label, place.scopeWith(others))
                }
            }

        override suspend fun operators(
            view: DashboardView,
            variable: VariableKey,
        ): Outcome<List<LabelFilter.Operator>> =
            threads.calculate {
                filtersAt(view, variable).then { place -> Outcome.Success(place.source.operators) }
            }

        private fun placeOf(
            view: DashboardView,
            key: VariableKey,
        ): Outcome<VariablePlace> {
            val period = periods.periodOf(view.resolved.dashboard)
            val range = period.rangeOf(view.window)
            val globals =
                globalsOf(profile = view.profile, resolved = view.resolved, window = view.window, period = period)
            val variables = if (key.section == null) view.resolved.variables else view.resolved.sections[key.section]
            val found = variables.orEmpty().find { it.variable.name == key.name }
            return when {
                range == null || globals == null -> {
                    Outcome.Failure(invalidPeriod(view.window))
                }

                found == null -> {
                    Outcome.Failure(StackError.NotFound)
                }

                else -> {
                    val all = globals.withRange(range)
                    Outcome.Success(
                        VariablePlace(
                            found = found,
                            values = Interpolation(variables.orEmpty(), all),
                            globals = all,
                            range = range,
                            period = period,
                        ),
                    )
                }
            }
        }

        private fun filtersAt(
            view: DashboardView,
            key: VariableKey,
        ): Outcome<FilterPlace> =
            placeOf(view, key).then { place ->
                val variable = place.found.variable as? Variable.Filters
                val uid = variable?.let { place.values.source(it.sourceUid) }.orEmpty()
                val source = filters.sourceOf(uid, view.resolved.dashboard)
                if (variable == null || source == null) {
                    Outcome.Failure(StackError.NotFound)
                } else {
                    val value = place.found.value as? VariableValue.Filtered
                    Outcome.Success(
                        FilterPlace(
                            variable = variable,
                            source = source,
                            filters = (variable.base + value?.filters.orEmpty()).filter(LabelFilter::isEffective),
                            scope =
                                SourceVariables.Scope(
                                    source = uid,
                                    expressions = view.expressionsFor(uid, place.period),
                                    filters = emptyList(),
                                    range = place.range,
                                ),
                        ),
                    )
                }
            }

        private data class VariablePlace(
            val found: ResolvedVariable,
            val values: Interpolation,
            val globals: Globals,
            val range: TimeRange,
            val period: QueryPeriod,
        )

        private class FilterPlace(
            val variable: Variable.Filters,
            val source: SourceVariables,
            val filters: List<LabelFilter>,
            private val scope: SourceVariables.Scope,
        ) {
            fun scopeWith(filters: List<LabelFilter>) = scope.copy(filters = filters)
        }
    }

// The queries of all panels that ask the data source. They are in the memory together, so they share one limit for what
// the values add and one for the complete texts.
private fun DashboardView.expressionsFor(
    uid: String,
    period: QueryPeriod,
): List<String> {
    val added = TextBudget()
    val complete = TextBudget()
    return resolved.rows
        .asSequence()
        .flatMap { it.panels }
        .flatMap { panel -> valuesFor(panel, period, added)?.let { expressionsOf(panel, uid, values = it) }.orEmpty() }
        .distinct()
        .filter(complete::take)
        .toList()
}

private fun expressionsOf(
    panel: Panel,
    uid: String,
    values: Interpolation,
): List<String> =
    panel.targets
        .filter { it.expression.isNotBlank() && values.source(it.sourceUid) == uid }
        .mapNotNull { (values.query(it.expression, it.language) as? Outcome.Success)?.value }
