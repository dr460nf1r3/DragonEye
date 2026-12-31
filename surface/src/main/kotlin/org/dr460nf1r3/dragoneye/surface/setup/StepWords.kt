package org.dr460nf1r3.dragoneye.surface.setup

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import org.dr460nf1r3.dragoneye.surface.R
import org.dr460nf1r3.dragoneye.surface.setup.SetupState.Step

/** What the screen says in one step. */
internal data class StepWords(
    @get:StringRes val title: Int,
    /** Null if the step has no list of choices. */
    @get:StringRes val empty: Int? = null,
    @get:StringRes val emptyHint: Int? = null,
)

internal val SetupState.words: StepWords
    get() =
        when (step) {
            Step.PROFILE -> {
                StepWords(
                    title = R.string.surface_choose_profile,
                    empty = R.string.surface_empty_profile,
                    emptyHint = R.string.surface_empty_profile_hint,
                )
            }

            Step.DASHBOARD -> {
                StepWords(
                    title = R.string.surface_choose_dashboard,
                    empty = R.string.surface_empty_dashboard,
                    emptyHint = R.string.surface_empty_dashboard_hint,
                )
            }

            Step.PANEL -> {
                StepWords(
                    title = if (hasCharts) R.string.surface_choose_chart else R.string.surface_choose_panel,
                    empty = if (hasCharts) R.string.surface_empty_chart else R.string.surface_empty_panel,
                    emptyHint =
                        if (hasCharts) R.string.surface_empty_chart_hint else R.string.surface_empty_panel_hint,
                )
            }

            Step.VARIABLES -> {
                StepWords(title = R.string.surface_choose_values)
            }
        }
