package org.dr460nf1r3.dragoneye.feature.health.stack

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.ZoneId

@Composable
internal fun StackHealthRoute(
    onBack: () -> Unit,
    onSignIn: () -> Unit,
    onOpenTargets: () -> Unit,
    onOpenRules: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StackHealthViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    StackHealthScreen(
        state = state,
        zone = ZoneId.systemDefault(),
        actions =
            StackHealthActions(
                onBack = onBack,
                onSignIn = onSignIn,
                onRefresh = viewModel::refresh,
                onOpenTargets = onOpenTargets,
                onOpenRules = onOpenRules,
            ),
        modifier = modifier,
    )
}
