package org.dr460nf1r3.dragoneye.core.dashboard.variables

import org.dr460nf1r3.dragoneye.core.dashboard.SourceVariables
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.ActiveFilters
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Interpolation
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.filtersIn
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.namesIn
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.source
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import javax.inject.Inject

/** The value of the ad hoc filters, and its effect on the queries. */
internal class FilterValues
    @Inject
    constructor(
        private val sources: Map<String, @JvmSuppressWildcards SourceVariables>,
    ) {
        /** A link has the filters as texts, because only the dashboard tells the type of a variable. */
        fun resolve(
            variable: Variable.Filters,
            wanted: VariableValue?,
            values: Interpolation,
            dashboard: Dashboard,
        ): ResolvedVariable {
            val filtered =
                when (wanted) {
                    is VariableValue.Filtered -> wanted
                    is VariableValue.Chosen -> filtersIn(wanted.options.map { it.value })
                    VariableValue.All, null -> VariableValue.Filtered(emptyList())
                }
            val source = sourceOf(values.source(variable.sourceUid), dashboard)
            val effective = filtered.filters.filter(LabelFilter::isEffective)
            val hasGroups = variable.hasGroups && source?.hasGroups == true
            return ResolvedVariable(
                variable = variable.copy(hasGroups = hasGroups),
                options = emptyList(),
                value = filtered,
                expression = source?.textOf(effective).orEmpty(),
            )
        }

        fun sourceOf(
            uid: String,
            dashboard: Dashboard,
        ): SourceVariables? = sources[dashboard.sourceTypes[uid]]

        /**
         * The [target] with the filters and the groups of its data source. Its references already have their values, so
         * [written] is the query of the dashboard. A query that names the variable already has the filters.
         */
        fun applied(
            target: Target,
            written: String,
            values: Interpolation,
            dashboard: Dashboard,
        ): Filtered {
            val source = sourceOf(target.sourceUid, dashboard)
            val active = values.variables.filters().filter { values.source(it.variable.sourceUid) == target.sourceUid }
            val filters = filtersOf(active, usedNames = namesIn(written))
            val expression = if (filters.isEmpty()) target.expression else source?.filtered(target.expression, filters)
            val groups = active.filter { it.variable.hasGroups }.flatMap { it.value.groups }
            return Filtered(
                target.copy(expression = expression ?: target.expression, groups = groups.distinct()),
                isComplete = expression != null,
            )
        }

        private fun filtersOf(
            active: List<ActiveFilters>,
            usedNames: Set<String>,
        ): List<LabelFilter> =
            active
                .asSequence()
                .filterNot { it.variable.name in usedNames }
                .flatMap { it.variable.base + it.value.filters }
                .filter(LabelFilter::isEffective)
                .toList()

        /** [isComplete] is false if the app cannot put the filters into the query. */
        data class Filtered(
            val target: Target,
            val isComplete: Boolean,
        )
    }
