package org.dr460nf1r3.dragoneye.core.surface

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** What the user wants to see in one widget. It has no name, so the file of the widgets has none either. */
@Serializable
public sealed interface WidgetChoice {
    public val profile: ProfileId

    @Serializable
    @SerialName("alerts")
    public data class Alerts(
        override val profile: ProfileId,
    ) : WidgetChoice

    @Serializable
    @SerialName("stat")
    public data class Stat(
        override val profile: ProfileId,
        val dashboard: String,
        val panel: PanelKey,
        /** What the user chose for the variables behind the panel. A missing one has the value of the dashboard. */
        val selection: VariableSelection = VariableSelection(),
    ) : WidgetChoice
}
