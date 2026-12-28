package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.model.stopped
import org.dr460nf1r3.dragoneye.core.ui.state.LocalPanelLogger
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.R as UiR

/** Where a calculation says that it failed. Without a [PanelBoundary] around it, the error goes on. */
public val LocalPanelFailure: ProvidableCompositionLocal<PanelFailure> =
    staticCompositionLocalOf { PanelFailure { throw it } }

/**
 * The border around the [content] of a panel, which must not end the app, whatever its data has. A calculation that
 * fails replaces the content with a message until the [inputs] change.
 */
@Composable
public fun PanelBoundary(
    vararg inputs: Any?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val current = inputs.toList()
    val newest = rememberUpdatedState(current)
    val logger = LocalPanelLogger.current
    val failure =
        remember(logger) {
            PanelFailure(newest::value) { error -> logger?.stopped("the calculation of a panel", error) }
        }
    Box(modifier, propagateMinConstraints = true) {
        if (failure.failedInputs == current) {
            PanelMessage(
                severity = Severity.WARNING,
                title = stringResource(UiR.string.ui_calculation_failed),
                explanation = stringResource(UiR.string.ui_calculation_failed_hint),
            )
        } else {
            CompositionLocalProvider(LocalPanelFailure provides failure, content = content)
        }
    }
}
