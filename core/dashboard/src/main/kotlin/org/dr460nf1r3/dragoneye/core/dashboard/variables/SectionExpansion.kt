package org.dr460nf1r3.dragoneye.core.dashboard.variables

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.last
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Interpolation
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.label
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Row
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.names
import org.dr460nf1r3.dragoneye.core.dashboard.variables.VariableResolution.Scope
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError

/** Makes the copies of the rows and the tabs, finds their variables, and leaves out what a condition hides. */
internal class SectionExpansion(
    private val resolution: VariableResolution,
    private val conditions: ConditionCheck,
    private val scope: Scope,
    private val keptIn: (SectionKey) -> KeptVariables,
) {
    private val childrenOf = scope.dashboard.rows.groupBy { it.parent }

    /** The variables of the sections stay provisional while the [variables] of the dashboard load. */
    suspend fun expand(variables: List<ResolvedVariable>): Outcome<Sections> {
        val isReady = variables.none { it.isLoading }
        val root =
            Place(
                copy = RepeatCopy(),
                key = null,
                owner = null,
                variables = variables,
                isWaiting = false,
            )
        val parts = expand(root, isReady)
        val error = parts.firstNotNullOfOrNull { it.error }
        return if (error == null) {
            Outcome.Success(
                Sections(
                    rows = parts.mapNotNull { it.row },
                    variables = parts.mapNotNull { it.variables }.toMap(),
                    waiting = parts.flatMapTo(mutableSetOf()) { it.waiting },
                    hasTooManyCopies = parts.any { it.hasTooManyCopies },
                ),
            )
        } else {
            Outcome.Failure(error)
        }
    }

    // The order is the one of the document, so a row comes before the rows in it.
    private suspend fun expand(
        parent: Place,
        isReady: Boolean,
    ): List<Part> =
        coroutineScope {
            val values = parent.values(scope)
            val children = childrenOf[parent.source].orEmpty()
            val copies = children.flatMap { row -> values.copiesOf(row.repeat, parent.copy).map { row to it } }
            val isCut = children.any { values.hasTooManyCopies(it.repeat, parent.copy) }
            val parts =
                copies.map { (row, copy) ->
                    async { expandCopy(row = row, copy = copy, parent = parent, isReady = isReady) }
                }
            parts.awaitAll().flatten() + Part(hasTooManyCopies = isCut)
        }

    private suspend fun expandCopy(
        row: Row,
        copy: RepeatCopy,
        parent: Place,
        isReady: Boolean,
    ): List<Part> {
        val key = SectionKey(row.key.value + copy.suffix)
        val outer = parent.variables.within(copy.scope)
        val isWaiting = parent.isWaiting || row.decidingNames().any(parent::isLoading)
        val own =
            variablesOf(
                row = row,
                key = key,
                outer = outer,
                isReady = isReady && !isWaiting,
            )
        if (own is Outcome.Failure) return listOf(Part(error = own.error))
        val variables = (own as Outcome.Success).value
        val owner = if (row.variables.isEmpty()) parent.owner else key
        val place =
            Place(
                copy = copy,
                key = key,
                owner = owner,
                variables = variables.around(outer),
                isWaiting = isWaiting,
                source = row.key,
            )
        val isVisible = conditions.check(row.conditions, place.conditionValues()).isVisible
        return if (isVisible) {
            listOf(partOf(row = row, key = key, place = place, parent = parent)) +
                expand(place, isReady)
        } else {
            emptyList()
        }
    }

    private suspend fun variablesOf(
        row: Row,
        key: SectionKey,
        outer: List<ResolvedVariable>,
        isReady: Boolean,
    ): Outcome<List<ResolvedVariable>> {
        val kept = keptIn(key)
        return when {
            row.variables.isEmpty() -> {
                Outcome.Success(emptyList())
            }

            isReady -> {
                val inner = scope.copy(kept = kept, outer = outer)
                resolution.steps(row.variables, inner).last()
            }

            else -> {
                Outcome.Success(row.variables.map { provisional(it, kept) })
            }
        }
    }

    private suspend fun partOf(
        row: Row,
        key: SectionKey,
        place: Place,
        parent: Place,
    ): Part {
        val values = place.values(scope)
        val panels =
            RepeatExpansion(values, place.owner).expand(row.panels, place.copy).mapNotNull { panel ->
                val verdict = conditions.check(panel.conditions, place.conditionValues(panel.scope))
                panel.copy(conditions = verdict.open).takeIf { verdict.isVisible }
            }
        return Part(
            row =
                row.copy(
                    title = row.title?.let(values.within(place.copy.scope)::label),
                    panels = panels,
                    key = key,
                    parent = parent.key,
                ),
            variables = if (row.variables.isEmpty()) null else key to place.variables,
            waiting = panels.filter { place.isWaiting || place.isWaitedBy(it) }.map { it.key },
            hasTooManyCopies = row.panels.any { values.hasTooManyCopies(it.repeat, place.copy) },
        )
    }

    data class Sections(
        val rows: List<Row>,
        val variables: Map<SectionKey, List<ResolvedVariable>>,
        val waiting: Set<PanelKey>,
        val hasTooManyCopies: Boolean,
    )

    private data class Part(
        val row: Row? = null,
        val variables: Pair<SectionKey, List<ResolvedVariable>>? = null,
        val waiting: List<PanelKey> = emptyList(),
        val hasTooManyCopies: Boolean = false,
        val error: StackError? = null,
    )
}

private fun Place.values(scope: Scope) = Interpolation(variables, scope.globals)

// The variables that decide how many copies of the row are visible.
private fun Row.decidingNames() = conditions?.names().orEmpty() + listOfNotNull(repeat)
