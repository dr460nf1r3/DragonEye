package org.dr460nf1r3.dragoneye.feature.settings.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenTopBar
import org.dr460nf1r3.dragoneye.core.ui.state.HeroMark
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

private val PAGE_WIDTH = 420.dp

/**
 * One message, and the buttons in [content] at the bottom. In a low window the buttons are below the message and scroll
 * with it, so nobody answers a question without the way to its text. The empty space above keeps the message in the
 * middle.
 */
@Composable
internal fun OnboardingPage(
    step: OnboardingStep,
    icon: Painter,
    title: String,
    explanation: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val spacing = MaterialTheme.spacing
    Scaffold(
        topBar = { ScreenTopBar(title = null, onBack = onBack, content = { StepMark(step) }) },
        modifier = modifier,
    ) { insets ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(insets)) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
                modifier =
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .fillMaxWidth()
                        .heightIn(min = maxHeight)
                        .padding(spacing.screenMargin),
            ) {
                Spacer(Modifier)
                Message(icon = icon, title = title, explanation = explanation)
                Column(
                    verticalArrangement = Arrangement.spacedBy(spacing.itemGap),
                    modifier = Modifier.padding(top = spacing.sectionGap).widthIn(max = PAGE_WIDTH).fillMaxWidth(),
                    content = content,
                )
            }
        }
    }
}

@Composable
private fun Message(
    icon: Painter,
    title: String,
    explanation: String,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.partGap),
        modifier = Modifier.widthIn(max = PAGE_WIDTH),
    ) {
        HeroMark(icon)
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMediumEmphasized,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = explanation,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
