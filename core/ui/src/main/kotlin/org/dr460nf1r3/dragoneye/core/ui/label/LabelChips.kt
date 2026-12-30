package org.dr460nf1r3.dragoneye.core.ui.label

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/** All [labels] of an alert or a silence. A long value has several lines. With [onSelect] each pill is a button. */
@Composable
public fun LabelChips(
    labels: Labels,
    modifier: Modifier = Modifier,
    onSelect: ((String, String) -> Unit)? = null,
) {
    ChipRow(modifier) {
        labels.values.forEach { (name, value) ->
            Pill(
                text = PillText(value = value, name = "$name: "),
                onClick = onSelect?.let { select -> { select(name, value) } },
            )
        }
    }
}

@Composable
internal fun SampleLabels(modifier: Modifier = Modifier) {
    LabelChips(
        labels =
            Labels(
                mapOf(
                    "alertname" to "HighRequestLatency",
                    "severity" to "critical",
                    "instance" to "web-1:9100",
                    "id" to "/system.slice/system-systemd\\x2dcryptsetup.slice/systemd-cryptsetup@root.service",
                ),
            ),
        modifier = modifier.padding(MaterialTheme.spacing.screenMargin),
    )
}

@PreviewLightDark
@Composable
private fun LabelChipsPreview() {
    DragonEyeTheme(isMotionRemoved = false) {
        Surface { SampleLabels() }
    }
}
