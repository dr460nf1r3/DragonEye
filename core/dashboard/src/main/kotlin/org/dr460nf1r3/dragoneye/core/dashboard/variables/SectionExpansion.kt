package org.dr460nf1r3.dragoneye.core.dashboard.variables

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.last
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Interpolation
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.TextBudget
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.label
import org.dr460nf1r3.dragoneye.core.dashboard.links.FieldLinks
import org.dr460nf1r3.dragoneye.core.dashboard.links.LinkAddresses
import org.dr460nf1r3.dragoneye.core.dashboard.mapOrFail
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Row
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.names
import org.dr460nf1r3.dragoneye.core.dashboard.variables.VariableResolution.Scope
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.then

/** Makes the copies of the rows and the tabs, finds their variables, and leaves out what a condition hides. */
internal class SectionExpansion(
    private val resolution: VariableResolution,
    private val conditions: ConditionCheck,
    private val scope: Scope,
    private val keptIn: (SectionKey) -> KeptVariables,
) {
    private val texts = TextBudget()
    private val copies = CopyBudget()
    private val links = FieldLinks(LinkAddresses(scope.profile.grafanaUrl, uid = scope.dashboard.uid).base)
    private val childrenOf = scope.dashboard.rows.groupBy { it.parent }
    private val sizes = mutableMapOf<SectionKey, Int>()

    /** The variables of the sections stay provisional while the [variables] of the dashboard load. */
    suspend fun expand(variables: List<ResolvedVariable>): Outcome<Sections> {
        val root = Place(copy = RepeatCopy(), variables = variables, isWaiting = false)
        return placesIn(root, isReady = variables.none { it.isLoading }).then { places ->
            val parts = places.map { partOf(it) }
            val owners = places.filter { it.key == it.ownerKey() }
            Outcome.Success(
                Sections(
                    rows = parts.map { it.row },
                    variables = owners.associate { checkNotNull(it.key) to it.variables },
                    waiting = parts.flatMapTo(mutableSetOf()) { it.waiting },
                    hasTooManyCopies = copies.isExceeded,
                ),
            )
        }
    }

    // Finds the rows of one level at a time. The rows count their copies in the same order each time, but the variables
    // of a level load together. The order of the result is the one of the document.
    private suspend fun placesIn(
        root: Place,
        isReady: Boolean,
    ): Outcome<List<Place>> {
        val inner = mutableMapOf<Place, List<Place>>()
        var level = listOf(root)
        while (level.isNotEmpty()) {
            when (val found = placesBelow(level, isReady)) {
                is Outcome.Failure -> return found
                is Outcome.Success -> inner += found.value
            }
            level = level.flatMap { inner[it].orEmpty() }
        }
        return Outcome.Success(inner.below(root))
    }

    private suspend fun placesBelow(
        parents: List<Place>,
        isReady: Boolean,
    ): Outcome<Map<Place, List<Place>>> =
        coroutineScope {
            val found =
                parents.map { parent ->
                    val values = valuesAt(parent)
                    childrenOf[parent.row?.key].orEmpty().flatMap { row ->
                        values
                            .copiesOf(repeat = row.repeat, parent = parent.copy, budget = copies, size = sizeOf(row))
                            .map { copy ->
                                async { placeOf(row = row, copy = copy, parent = parent, isReady = isReady) }
                            }
                    }
                }
            val places = found.map { it.awaitAll() }.mapOrFail { inParent -> inParent.mapOrFail { it } }
            places.then { all -> Outcome.Success(parents.zip(all.map { it.filterNotNull() }).toMap()) }
        }

    // Null if a condition hides the row.
    private suspend fun placeOf(
        row: Row,
        copy: RepeatCopy,
        parent: Place,
        isReady: Boolean,
    ): Outcome<Place?> {
        val outer = parent.variables.within(copy.scope)
        val isWaiting = parent.isWaiting || row.decidingNames().any(parent::isLoading)
        val found = variablesOf(row = row, key = copy.keyOf(row), outer = outer, isReady = isReady && !isWaiting)
        return found.then { variables ->
            val place =
                Place(
                    copy = copy,
                    variables = variables.around(outer),
                    isWaiting = isWaiting,
                    row = row,
                    parent = parent,
                )
            val isVisible = conditions.check(row.conditions, place.conditionValues()).isVisible
            Outcome.Success(place.takeIf { isVisible })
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

    private suspend fun partOf(place: Place): Part {
        val row = checkNotNull(place.row)
        val values = valuesAt(place)
        val copied =
            RepeatExpansion(values = values, section = place.ownerKey(), budget = copies, links = links)
                .expand(row.panels, place.copy)
        val panels =
            copied.mapNotNull { panel ->
                val verdict = conditions.check(panel.conditions, place.conditionValues(panel.scope))
                panel.copy(conditions = verdict.open).takeIf { verdict.isVisible }
            }
        return Part(
            row =
                row.copy(
                    title = row.title?.let(values.within(place.copy.scope)::label),
                    panels = panels,
                    key = checkNotNull(place.key),
                    parent = place.parent?.key,
                ),
            waiting = panels.filter { place.isWaiting || place.isWaitedBy(it) }.map { it.key },
        )
    }

    // Each copy of a row has all of its panels and rows, also the ones that have no repeat of their own.
    private fun sizeOf(row: Row): Int =
        sizes.getOrPut(row.key) { 1 + row.panels.size + childrenOf[row.key].orEmpty().sumOf(::sizeOf) }

    private fun valuesAt(place: Place) = Interpolation(place.variables, scope.globals, budget = texts)

    data class Sections(
        val rows: List<Row>,
        val variables: Map<SectionKey, List<ResolvedVariable>>,
        val waiting: Set<PanelKey>,
        val hasTooManyCopies: Boolean,
    )

    private data class Part(
        val row: Row,
        val waiting: List<PanelKey>,
    )
}

private fun Map<Place, List<Place>>.below(place: Place): List<Place> =
    get(place).orEmpty().flatMap { listOf(it) + below(it) }

// The variables that decide how many copies of the row are visible.
private fun Row.decidingNames() = conditions?.names().orEmpty() + listOfNotNull(repeat)
