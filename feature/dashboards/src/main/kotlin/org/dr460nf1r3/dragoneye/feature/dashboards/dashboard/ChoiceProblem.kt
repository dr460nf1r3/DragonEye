package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.feature.dashboards.R

/** Why the user cannot change the time and the variables, or null if they can. */
@Composable
@ReadOnlyComposable
internal fun DashboardState.Content.choiceProblem(): String? =
    snapshot?.let { stringResource(R.string.dashboards_saved_choice_disabled) }
