package org.dr460nf1r3.dragoneye.core.ui.permission

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.dialog.QuestionDialog
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme

/** Explains the permission before Android asks for it, because Android shows its own question at most two times. */
@Composable
public fun LocalNetworkDialog(
    host: String,
    onAnswer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val request = rememberLocalNetworkRequest { onAnswer() }
    QuestionDialog(
        title = stringResource(R.string.ui_local_server),
        text = stringResource(R.string.ui_local_server_hint, host),
        confirmLabel = stringResource(R.string.ui_continue),
        onConfirm = request,
        onDismiss = onAnswer,
        modifier = modifier,
        dismissLabel = stringResource(R.string.ui_not_now),
    )
}

@PreviewLightDark
@Composable
private fun LocalNetworkDialogPreview() {
    DragonEyeTheme(isMotionRemoved = false) { LocalNetworkDialog(host = "grafana.example.org", onAnswer = {}) }
}
