package org.dr460nf1r3.dragoneye.feature.logs.editor

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.logs.LogSource
import org.dr460nf1r3.dragoneye.core.logs.logql.BuilderQuery
import org.dr460nf1r3.dragoneye.core.logs.logql.isLabelName
import org.dr460nf1r3.dragoneye.core.logs.related.selectorFor
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import javax.inject.Inject

/** Asks Loki for the names of the labels and for their values. A new question stops the one before it. */
internal class LabelSearch
    @Inject
    constructor(
        private val source: LogSource,
    ) {
        private val current = MutableStateFlow(LabelChoices())
        private var asking: Job? = null
        val choices: StateFlow<LabelChoices> = current.asStateFlow()

        /**
         * The names if [label] is null. Only the streams that match the [others] count, as far as Loki accepts these.
         */
        fun ask(
            scope: CoroutineScope,
            place: Place,
            label: String?,
            others: List<LabelMatcher>,
        ) {
            asking?.cancel()
            current.value = LabelChoices(label)
            asking =
                scope.launch {
                    val selector = BuilderQuery(others).takeIf { it.isRunnable }?.toString()
                    val answer = place.ask(label, selector)
                    current.value =
                        when (answer) {
                            is Outcome.Success -> LabelChoices(label, entries = answer.value.usableFor(label))
                            is Outcome.Failure -> LabelChoices(label, entries = emptyList(), error = answer.error)
                        }
                }
        }

        /** The selector from those [matchers] whose labels Loki has. */
        suspend fun selectorFor(
            place: Place,
            matchers: List<LabelMatcher>,
        ): Outcome<String?> =
            source.selectorFor(matchers = matchers, profile = place.profile, source = place.uid, range = place.range)

        private suspend fun Place.ask(
            label: String?,
            selector: String?,
        ): Outcome<List<String>> =
            if (label == null) {
                source.labelNames(profile = profile, source = uid, range = range, selector = selector)
            } else {
                source.labelValues(profile = profile, source = uid, label = label, range = range, selector = selector)
            }

        data class Place(
            val profile: Profile,
            val uid: String,
            val range: TimeRange,
        )
    }

internal fun List<String>.usableFor(label: String?): List<String> = if (label == null) filter(::isLabelName) else this
