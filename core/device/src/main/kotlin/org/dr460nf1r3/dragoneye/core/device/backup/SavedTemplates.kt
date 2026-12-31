package org.dr460nf1r3.dragoneye.core.device.backup

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplate

/** The templates by the digest of their user, as in [SavedQueries]. */
@Serializable
internal data class SavedTemplates(
    val users: Map<String, List<SilenceTemplate>>,
) {
    /** False for a template that no form saves, and for two with one name. */
    val isValid: Boolean
        get() = users.values.all { all -> all.all { it.isValid } && all.distinctBy { it.name }.size == all.size }
}
