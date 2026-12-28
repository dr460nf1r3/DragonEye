package org.dr460nf1r3.dragoneye.feature.settings.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.settings.R

private val DOT = 8.dp
private val CURRENT = 24.dp

/** How far the user is, at the end of the top bar. The bar has a small space of its own there. */
@Composable
internal fun StepMark(
    step: OnboardingStep,
    modifier: Modifier = Modifier,
) {
    val steps = OnboardingStep.entries
    val description = stringResource(R.string.settings_step, step.ordinal + 1, steps.size)
    val spacing = MaterialTheme.spacing
    Row(
        horizontalArrangement = Arrangement.spacedBy(spacing.lineGap),
        modifier =
            modifier
                .padding(end = spacing.cardPadding - spacing.lineGap)
                .semantics { contentDescription = description },
    ) {
        steps.forEach { each ->
            val colors = MaterialTheme.colorScheme
            Box(
                Modifier
                    .width(if (each == step) CURRENT else DOT)
                    .height(DOT)
                    .background(if (each <= step) colors.primary else colors.outlineVariant, CircleShape),
            )
        }
    }
}
