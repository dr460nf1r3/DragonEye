package org.dr460nf1r3.dragoneye.data.alertmanager

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId

/** The answer to a silence that Alertmanager accepted. */
@Serializable
internal data class SavedSilence(
    private val silenceID: String,
) {
    fun toId(): SilenceId = SilenceId(silenceID)
}
