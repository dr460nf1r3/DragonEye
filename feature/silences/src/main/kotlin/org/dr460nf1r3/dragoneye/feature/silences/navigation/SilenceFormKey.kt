package org.dr460nf1r3.dragoneye.feature.silences.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplate
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import org.dr460nf1r3.dragoneye.core.ui.navigation.Prefill
import java.time.Instant

/**
 * The form for a silence. It starts with the content of [silence] or of the [template], or with the labels of the alert
 * [fingerprint].
 */
@Serializable
data class SilenceFormKey(
    /** The value of a `SilenceId`. */
    val silence: String? = null,
    /** The value of a `Fingerprint`. */
    val fingerprint: String? = null,
    /** The content, because the template itself can change or go. */
    val template: SilenceTemplate? = null,
    /** Changes the content before the user sees it. */
    val prefill: Prefill<Values>? = null,
) : NavKey {
    /** What another screen writes into the form. Null keeps what the form has without it. */
    @Serializable
    data class Values(
        val matchers: List<LabelMatcher>? = null,
        /** From the moment when the form opens. It wins over the [end]. */
        val minutes: Long? = null,
        @Serializable(InstantSerializer::class)
        val end: Instant? = null,
        val comment: String? = null,
    )
}
