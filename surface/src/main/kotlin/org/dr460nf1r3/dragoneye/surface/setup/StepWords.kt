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

internal val Step.words: StepWords
    get() =
        when (this) {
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
                    title = R.string.surface_choose_panel,
                    empty = R.string.surface_empty_panel,
                    emptyHint = R.string.surface_empty_panel_hint,
                )
            }

            Step.VARIABLES -> {
                StepWords(title = R.string.surface_choose_values)
            }
        }
