package org.dr460nf1r3.dragoneye.feature.settings.form

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.dr460nf1r3.dragoneye.core.ui.dialog.QuestionDialog
import org.dr460nf1r3.dragoneye.core.ui.permission.rememberLocalNetworkRequest
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.settings.R

/** Explains the permission before Android asks for it, because Android shows its own question at most two times. */
@Composable
internal fun LocalNetworkDialog(
    host: String,
    onAnswer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val request = rememberLocalNetworkRequest { onAnswer() }
    QuestionDialog(
        title = stringResource(R.string.settings_local_network),
        text = stringResource(R.string.settings_local_network_text, host),
        confirmLabel = stringResource(R.string.settings_local_network_continue),
        onConfirm = request,
        onDismiss = onAnswer,
        modifier = modifier,
        dismissLabel = stringResource(R.string.settings_not_now),
    )
}

@PreviewLightDark
@Composable
private fun LocalNetworkDialogPreview() {
    DragonEyeTheme(isMotionRemoved = false) { LocalNetworkDialog(host = "grafana.example.org", onAnswer = {}) }
}
