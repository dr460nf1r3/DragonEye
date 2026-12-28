package org.dr460nf1r3.dragoneye.feature.dashboards.component

import androidx.annotation.StringRes
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot.Omission
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.feature.dashboards.R

/** Why a panel has no result and will not get one until the stack answers. */
internal enum class PanelAbsence(
    @param:StringRes val text: Int,
) {
    NOT_SAVED(R.string.dashboards_panel_not_saved),
    TOO_LARGE(R.string.dashboards_panel_too_large),
    CONFIDENTIAL(R.string.dashboards_panel_confidential),
}

internal fun DashboardSnapshot.absenceOf(panel: PanelKey): PanelAbsence? =
    when (omitted[panel]) {
        Omission.TOO_LARGE -> PanelAbsence.TOO_LARGE
        Omission.CONFIDENTIAL -> PanelAbsence.CONFIDENTIAL
        null -> PanelAbsence.NOT_SAVED.takeUnless { panel in panels }
    }
