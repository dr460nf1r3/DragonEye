package org.dr460nf1r3.dragoneye.feature.alerts.feed

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.alerts.kept.alerts
import org.dr460nf1r3.dragoneye.core.alerts.kept.silences
import org.dr460nf1r3.dragoneye.core.kept.KeptStore
import org.dr460nf1r3.dragoneye.core.model.Dated
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.isRefusal
import org.dr460nf1r3.dragoneye.core.model.then
import javax.inject.Inject

/** Reads the alerts together with the silences that explain them, from the server or from the phone. */
internal class AlertReader
    @Inject
    constructor(
        private val source: AlertSource,
        private val control: SilenceControl,
        private val store: KeptStore,
    ) {
        suspend fun kept(profile: Profile): Dated<SilencedAlerts>? =
            store.alerts(profile)?.let { (alerts, readAt) ->
                val silences = store.silences(profile)?.value.orEmpty()
                Dated(SilencedAlerts(alerts, silences.associateBy(Silence::id)), readAt)
            }

        /** Without an answer about the silences, the alerts have the ones of the [last] reading. */
        fun complete(
            last: SilencedAlerts,
            next: SilencedAlerts,
        ): SilencedAlerts {
            val isKnown = next.problem?.isRefusal == false
            return if (isKnown) next.copy(silences = last.silences) else next
        }

        suspend fun read(profile: Profile): Outcome<SilencedAlerts> =
            coroutineScope {
                val silences = async { control.silences(profile) }
                val answer =
                    source.alerts(profile).then { alerts ->
                        Outcome.Success(
                            when (val all = silences.await()) {
                                is Outcome.Success -> {
                                    SilencedAlerts(alerts, all.value.associateBy(Silence::id))
                                }

                                is Outcome.Failure -> {
                                    SilencedAlerts(alerts, silences = emptyMap(), problem = all.error)
                                }
                            },
                        )
                    }
                silences.cancel()
                answer
            }
    }
