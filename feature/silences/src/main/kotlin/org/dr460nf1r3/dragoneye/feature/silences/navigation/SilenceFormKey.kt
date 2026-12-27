package org.dr460nf1r3.dragoneye.feature.silences.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** The form for a silence. It starts with the content of [silence] or with the labels of the alert [fingerprint]. */
@Serializable
data class SilenceFormKey(
    /** The value of a `SilenceId`. */
    val silence: String? = null,
    /** The value of a `Fingerprint`. */
    val fingerprint: String? = null,
) : NavKey
