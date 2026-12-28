package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.then
import java.time.Duration
import java.time.ZonedDateTime

/**
 * Tells the user that a silence ends soon. It is not a part of [AlertNotifier], because another attempt after a failure
 * must not repeat the sound of an alert. The app must have only one of it.
 */
public class SilenceNotifier(
    private val silences: SilenceControl,
    private val board: NotificationBoard,
    private val queue: RefreshQueue,
    /** The name of the user in Grafana, which the app writes into each silence. */
    private val creator: suspend (ProfileId) -> Outcome<String>,
    /** In the zone where the phone is now. */
    private val now: () -> ZonedDateTime,
) {
    private val store = board.store
    private val display = board.display
    private val turn = Mutex()

    /** A failure changes nothing, so the wake-up of an earlier refresh stays. */
    public suspend fun refresh(profile: Profile): Outcome<Unit> =
        turn.withLock {
            val page = board.open(profile.id)
            val rule = store.rules.first().silences
            when {
                !display.canShow() -> {
                    Outcome.Success(Unit)
                }

                !rule.isOn -> {
                    apply(page = page, profile = profile, silences = emptyList(), user = "")
                }

                else -> {
                    silences.silences(profile).then { all ->
                        creator(profile.id).then { user ->
                            apply(page = page, profile = profile, silences = all, user = user)
                        }
                    }
                }
            }
        }

    private suspend fun apply(
        page: NotificationBoard.Page,
        profile: Profile,
        silences: List<Silence>,
        user: String,
    ): Outcome<Unit> {
        val rules = store.rules.first()
        val moment = now()
        val plan =
            planSilences(
                silences = silences.filter { rules.silences.isForAll || it.creator == user },
                shown =
                    store
                        .state(profile.id)
                        .first()
                        .silences,
                lead = Duration.ofMinutes(rules.silences.leadMinutes.toLong()),
                now = moment.toInstant(),
                delivery = rules.silenceDeliveryAt(moment),
            )
        val content = plan.show.map { it.copy(isOwn = it.silence.creator == user) }
        page.change {
            display.showSilences(profile, plan.copy(show = content))
            store.updateState(profile.id) { it.copy(silences = plan.shown) }
        }
        queue.refreshSilencesAt(profile.id, plan.next)
        return Outcome.Success(Unit)
    }
}
