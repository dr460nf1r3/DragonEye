package org.dr460nf1r3.dragoneye.feature.alerts.action

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.BatchSubmission
import org.dr460nf1r3.dragoneye.core.alerts.PlacedSilence
import org.dr460nf1r3.dragoneye.core.alerts.RemoteControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.alerts.SilenceOrder
import org.dr460nf1r3.dragoneye.core.alerts.expireAll
import org.dr460nf1r3.dragoneye.core.alerts.matches
import org.dr460nf1r3.dragoneye.core.alerts.onlyFor
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.finishWrite
import org.dr460nf1r3.dragoneye.core.model.then
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionState.Running
import org.dr460nf1r3.dragoneye.feature.alerts.action.SelectedAction.Failed
import org.dr460nf1r3.dragoneye.feature.alerts.action.SelectedAction.Part
import org.dr460nf1r3.dragoneye.feature.alerts.action.SelectedAction.Placed
import org.dr460nf1r3.dragoneye.feature.alerts.action.SelectedAction.Planned
import org.dr460nf1r3.dragoneye.feature.alerts.feed.ShownAlerts
import javax.inject.Inject

/**
 * Silences each alert of a selection by itself. One silence for all of them would only have their common labels, so it
 * would also match alerts that nobody selected.
 */
internal class SelectionControl
    @Inject
    constructor(
        private val remote: RemoteControl,
        private val silences: SilenceControl,
        private val drafts: UserDrafts,
        private val states: ActionStates,
    ) {
        suspend fun handle(
            event: ActionEvent.OfSelection,
            shown: ShownAlerts,
        ) {
            when (event) {
                is ActionEvent.StartEach -> run(shown.actionOf(event))
                is ActionEvent.ConfirmEach -> run(event.action, isConfirmed = true)
                is ActionEvent.ChooseSilenceOfEach -> choose(event.selected, shown)
            }
        }

        /** Shows what is left if a part fails, so the user can take that back again. */
        suspend fun takeBack(placed: List<PlacedSilence>) =
            finishWrite {
                val problems =
                    silences.expireAll(placed).mapNotNull { (silence, end) ->
                        (end as? Outcome.Failure)?.let { silence to it.error }
                    }
                val notice =
                    if (problems.isEmpty()) {
                        ActionNotice.Undone
                    } else {
                        ActionNotice.UndoEachFailed(problems.map { it.first }, problems.first().second)
                    }
                states.show(notice)
            }

        private fun ShownAlerts.actionOf(event: ActionEvent.StartEach) =
            SelectedAction(
                event.actions.mapNotNull { (profile, action) ->
                    alertsOf(profile)?.let { Part(it.profile, it.alerts, action) }
                },
            )

        private fun choose(
            selected: List<AlertsOf>,
            shown: ShownAlerts,
        ) {
            val matched =
                selected.sumOf { (profile, alerts) ->
                    val firing = shown.alertsOf(profile)?.alerts.orEmpty()
                    val own = alerts.mapNotNull { drafts.preview(listOf(it))?.onlyFor(it, alerts, firing) }
                    firing.count { alert -> own.any { it.matches(alert) } }
                }
            states.choose(SilenceChoice.Each(selected = selected, matched = matched, openedAt = drafts.now))
        }

        private suspend fun run(
            action: SelectedAction,
            isConfirmed: Boolean = false,
        ) = states.run(action.parts.map { Running(it.profile.id, it.action) }) {
            val planned = coroutineScope { action.parts.map { async { plan(it) } }.awaitAll() }.flatten()
            val orders = planned.mapNotNull { (it.order as? Outcome.Success)?.value }
            if (orders.any { drafts.isLate(it.draft) }) {
                states.show(ActionNotice.Refused(ActionNotice.Reason.ENDS_TOO_EARLY))
            } else {
                when (val end = remote.submitAll(orders, isConfirmed)) {
                    is BatchSubmission.Waiting -> {
                        states.ask(ActionState.Question(ActionEvent.ConfirmEach(action), end.question))
                    }

                    is BatchSubmission.Ended -> {
                        states.show(action.noticeOf(planned, end.results))
                    }
                }
            }
        }

        private suspend fun plan(part: Part): List<Planned> {
            val user = drafts.userOf(part.profile)
            return part.action.alerts.map { alert ->
                Planned(part.profile, alert, user.then { orderOf(part, alert, it) })
            }
        }

        private fun orderOf(
            part: Part,
            alert: Alert,
            user: String,
        ): Outcome<SilenceOrder> =
            drafts
                .draftOf(action = part.action, alerts = listOf(alert), profile = part.profile, user = user)
                ?.run {
                    val own = onlyFor(alert = alert, selected = part.action.alerts, firing = part.firing)
                    Outcome.Success(SilenceOrder(part.profile, own))
                }
                ?: Outcome.Failure(StackError.Malformed("An alert without labels"))
    }

internal fun SelectedAction.noticeOf(
    planned: List<Planned>,
    results: Map<SilenceOrder, Outcome<SilenceId>>,
): ActionNotice.DoneEach {
    val placed = mutableListOf<Placed>()
    val failed = mutableListOf<Failed>()
    planned.forEach { (profile, alert, order) ->
        when (val end = order.then { results.getValue(it) }) {
            is Outcome.Success -> placed += Placed(PlacedSilence(profile, end.value), alert)
            is Outcome.Failure -> failed += Failed(profile, alert, end.error)
        }
    }
    val saved = results.filterValues { it is Outcome.Success }.keys
    return ActionNotice.DoneEach(
        action = parts.first().action,
        alerts =
            parts.sumOf { part ->
                val own = saved.filter { it.profile == part.profile }
                part.firing.count { alert -> own.any { it.draft.matches(alert) } }
            },
        end = saved.minOfOrNull { it.draft.end },
        placed = placed,
        failed = failed,
    )
}
