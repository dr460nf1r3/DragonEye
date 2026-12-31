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
    public sealed interface OfPanel : WidgetChoice {
        public val dashboard: String
        public val panel: PanelKey

        /** What the user chose for the variables behind the panel. A missing one has the value of the dashboard. */
        public val selection: VariableSelection
    }

    @Serializable
    @SerialName("stat")
    public data class Stat(
        override val profile: ProfileId,
        override val dashboard: String,
        override val panel: PanelKey,
        override val selection: VariableSelection = VariableSelection(),
    ) : OfPanel

    @Serializable
    @SerialName("chart")
    public data class Chart(
        override val profile: ProfileId,
        override val dashboard: String,
        override val panel: PanelKey,
        override val selection: VariableSelection = VariableSelection(),
    ) : OfPanel
}
