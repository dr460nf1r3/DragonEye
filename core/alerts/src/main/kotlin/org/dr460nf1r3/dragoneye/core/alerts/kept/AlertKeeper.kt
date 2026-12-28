package org.dr460nf1r3.dragoneye.core.alerts.kept

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertObserver
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceObserver
import org.dr460nf1r3.dragoneye.core.kept.Dated
import org.dr460nf1r3.dragoneye.core.kept.KeptEntry
import org.dr460nf1r3.dragoneye.core.kept.KeptKind
import org.dr460nf1r3.dragoneye.core.kept.KeptWriter
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import java.time.Clock

/** Keeps the last alerts and the last silences, from whichever part of the app they come. */
public class AlertKeeper(
    private val writer: KeptWriter,
    private val clock: Clock,
) : AlertObserver,
    SilenceObserver {
    override suspend fun onAlerts(
        profile: Profile,
        answer: Outcome<List<Alert>>,
    ) {
        if (answer is Outcome.Success) save(profile, KEPT_ALERTS, answer.value)
    }

    override suspend fun onSilences(
        profile: Profile,
        silences: List<Silence>,
    ) {
        save(profile, KEPT_SILENCES, silences)
    }

    private fun <T> save(
        profile: Profile,
        kind: KeptKind<T>,
        value: T,
    ) {
        val id = profile.alertmanagerUid ?: return
        writer.save(profile, KeptEntry(kind, id, Dated(value, clock.instant())))
    }
}
