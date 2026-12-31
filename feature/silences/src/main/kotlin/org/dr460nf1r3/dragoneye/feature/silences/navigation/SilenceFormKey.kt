package org.dr460nf1r3.dragoneye.feature.silences.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplate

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
) : NavKey
