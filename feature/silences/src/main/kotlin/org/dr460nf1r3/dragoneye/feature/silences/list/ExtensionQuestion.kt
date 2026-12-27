package org.dr460nf1r3.dragoneye.feature.silences.list

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import org.dr460nf1r3.dragoneye.core.alerts.Submission

/** The app did not extend the [silence] yet, because it matches many alerts. */
@Immutable
internal data class ExtensionQuestion(
    val silence: Silence,
    val period: SilencePeriod,
    val submission: Submission.NeedsConfirmation,
)
