package org.dr460nf1r3.dragoneye.feature.silences.form

import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import org.dr460nf1r3.dragoneye.core.model.Profile

/** The content of a form that opens. */
internal data class SilenceFormStart(
    /** The profile that was active then. The form stays with it. */
    val profile: Profile,
    val draft: SilenceDraft,
    /** The silence that the form changes. Null for a new one. */
    val before: Silence?,
    /** The time from now to the end of the draft. Null if the draft has the end of a silence. */
    val period: SilencePeriod?,
)
