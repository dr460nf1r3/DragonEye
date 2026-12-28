package org.dr460nf1r3.dragoneye.core.ui.label

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

// The height of a chip of Material.
private val CHIP_HEIGHT = 32.dp

/** All [labels] of an alert or a silence. A long value has several lines. With [onSelect] each chip is a button. */
@Composable
public fun LabelChips(
    labels: Labels,
    modifier: Modifier = Modifier,
    onSelect: ((String, String) -> Unit)? = null,
) {
    ChipRow(modifier) {
        labels.values.forEach { (name, value) ->
            LabelChip(name = name, value = value, onClick = onSelect?.let { select -> { select(name, value) } })
        }
    }
}

@Composable
private fun LabelChip(
    name: String,
    value: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val color = MaterialTheme.colorScheme.secondaryContainer
    val shape = MaterialTheme.shapes.large
    if (onClick == null) {
        Surface(color = color, shape = shape, modifier = modifier) { LabelText(name, value) }
    } else {
        Surface(onClick = onClick, color = color, shape = shape, modifier = modifier) { LabelText(name, value) }
    }
}

@Composable
private fun LabelText(
    name: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val spacing = MaterialTheme.spacing
    Text(
        text =
            buildAnnotatedString {
                append("$name: ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(value) }
            },
        style = MaterialTheme.typography.labelLarge,
        modifier =
            modifier
                .heightIn(min = CHIP_HEIGHT)
                .wrapContentHeight()
                .padding(horizontal = spacing.chipPadding, vertical = spacing.lineGap),
    )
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
