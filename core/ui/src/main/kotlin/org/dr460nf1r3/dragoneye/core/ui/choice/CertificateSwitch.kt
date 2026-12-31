package org.dr460nf1r3.dragoneye.core.ui.choice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/**
 * The trust for the certificate authorities that the user installed. The [warning] says who can then read what. It only
 * appears with the switch, so it stays noticeable.
 */
@Composable
public fun CertificateSwitch(
    isTrusted: Boolean,
    onChange: (Boolean) -> Unit,
    warning: String,
    modifier: Modifier = Modifier,
    switchModifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.cardGap), modifier = modifier) {
        SwitchRow(
            name = stringResource(R.string.ui_user_certificates),
            hint = stringResource(R.string.ui_user_certificates_hint),
            isOn = isTrusted,
            onChange = onChange,
            modifier = switchModifier,
        )
        if (isTrusted) {
            NoticeCard(
                severity = Severity.WARNING,
                title = stringResource(R.string.ui_user_certificates_warning),
                explanation = warning,
            )
        }
    }
}
