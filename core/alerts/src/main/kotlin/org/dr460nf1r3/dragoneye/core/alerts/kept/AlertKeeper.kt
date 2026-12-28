package org.dr460nf1r3.dragoneye.core.alerts.kept

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertObserver
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceObserver
import org.dr460nf1r3.dragoneye.core.kept.KeptEntry
import org.dr460nf1r3.dragoneye.core.kept.KeptKind
import org.dr460nf1r3.dragoneye.core.kept.KeptWriter
import org.dr460nf1r3.dragoneye.core.model.Dated
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.isDenial
import java.time.Clock

/** Keeps the last alerts and the last silences, from whichever part of the app they come. A refusal deletes them. */
public class AlertKeeper(
    private val writer: KeptWriter,
    private val clock: Clock,
) : AlertObserver,
    SilenceObserver {
    override suspend fun onAlerts(
        profile: Profile,
        answer: Outcome<List<Alert>>,
    ) {
        keep(profile, KEPT_ALERTS, answer)
    }

    override suspend fun onSilences(
        profile: Profile,
        answer: Outcome<List<Silence>>,
    ) {
        keep(profile, KEPT_SILENCES, answer)
    }

    private suspend fun <T> keep(
        profile: Profile,
        kind: KeptKind<T>,
        answer: Outcome<T>,
    ) {
        val id = profile.alertmanagerUid ?: return
        when (answer) {
            is Outcome.Success -> writer.save(profile, KeptEntry(kind, id, Dated(answer.value, clock.instant())))
            is Outcome.Failure -> if (answer.error.isDenial) writer.delete(profile, kind, id)
        }
    }
}
