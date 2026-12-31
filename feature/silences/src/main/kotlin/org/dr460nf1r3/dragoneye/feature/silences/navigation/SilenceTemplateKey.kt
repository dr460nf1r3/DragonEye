package org.dr460nf1r3.dragoneye.feature.silences.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplate

/** The form for a template. It starts with the content of [template]. */
@Serializable
data class SilenceTemplateKey(
    val template: SilenceTemplate,
    /** The name of the template that the form changes. Null for a new one. */
    val changed: String? = null,
) : NavKey
