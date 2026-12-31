package org.dr460nf1r3.dragoneye.feature.silences.problem

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.model.ProfileOwners
import javax.inject.Inject
import javax.inject.Singleton

/** What the user must learn about the writes whose screen is closed. The app shows it above all screens. */
@Singleton
class SilenceProblems
    @Inject
    constructor(
        private val owners: ProfileOwners,
    ) {
        private val open = MutableStateFlow(emptyList<SilenceProblem>())

        /** The oldest one that the user did not close. Null for another user than the one who gave the order. */
        val first: Flow<SilenceProblem?> = open.flatMapLatest(::firstVisible).distinctUntilChanged()

        fun close(problem: SilenceProblem) {
            open.update { it - problem }
        }

        internal fun add(problem: SilenceProblem) {
            open.update { if (problem in it) it else it + problem }
        }

        private fun firstVisible(problems: List<SilenceProblem>): Flow<SilenceProblem?> =
            if (problems.isEmpty()) {
                flowOf(null)
            } else {
                combine(problems.map(::visible)) { all -> all.firstNotNullOfOrNull { it } }
            }

        private fun visible(problem: SilenceProblem): Flow<SilenceProblem?> =
            owners.owner(problem.profile).map { owner -> problem.takeIf { it.owner == owner } }
    }
