package org.dr460nf1r3.dragoneye.feature.silences.template

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplate
import org.dr460nf1r3.dragoneye.core.ui.button.MainButton
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenColumn
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenTopBar
import org.dr460nf1r3.dragoneye.core.ui.layout.Section
import org.dr460nf1r3.dragoneye.core.ui.layout.barScroll
import org.dr460nf1r3.dragoneye.core.ui.layout.rememberBarScroll
import org.dr460nf1r3.dragoneye.core.ui.matcher.MatcherFields
import org.dr460nf1r3.dragoneye.core.ui.matcher.Matchers
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorCard
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.silences.R
import org.dr460nf1r3.dragoneye.feature.silences.component.TextInput

private const val HALF_AN_HOUR = 30

/** There is no back button when the list of the silences is next to this screen. */
@Composable
internal fun SilenceTemplateScreen(
    state: SilenceTemplateState,
    actions: SilenceTemplateActions,
    hasBackButton: Boolean,
    modifier: Modifier = Modifier,
) {
    val scroll = rememberBarScroll()
    val title = if (state.isNew) R.string.silences_template_new else R.string.silences_template_edit
    Scaffold(
        modifier = modifier.barScroll(scroll).imePadding(),
        topBar = {
            ScreenTopBar(stringResource(title), scroll = scroll, onBack = actions.onBack.takeIf { hasBackButton })
        },
    ) { insets -> TemplateFields(state, actions, insets) }
}

@Composable
private fun TemplateFields(
    state: SilenceTemplateState,
    actions: SilenceTemplateActions,
    insets: PaddingValues,
) {
    val template = state.template
    ScreenColumn(insets, gap = MaterialTheme.spacing.sectionGap) {
        TextInput(
            text = template.name,
            label = R.string.silences_template_name,
            hint = R.string.silences_template_name_hint,
            problem = state.nameProblem,
            onChange = { actions.onChange(template.copy(name = it)) },
        )
        Section(stringResource(R.string.silences_matchers)) {
            MatcherFields(
                matchers = Matchers(template.matchers),
                hasInvalid = TemplateProblem.INVALID_MATCHER in state.problems,
                onChange = { actions.onChange(template.copy(matchers = it)) },
                problem = state.matcherProblem,
            )
        }
        DurationSection(template.minutes, onChange = { actions.onChange(template.copy(minutes = it)) })
        Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.partGap)) {
            TextInput(
                text = template.comment,
                label = R.string.silences_comment,
                hint = R.string.silences_template_comment_hint,
                problem = null,
                onChange = { actions.onChange(template.copy(comment = it)) },
                lineLimits = TextFieldLineLimits.Default,
            )
            state.error?.let { ErrorCard(error = it, onRetry = null, onSignIn = actions.onSignIn) }
            MainButton(
                text = stringResource(R.string.silences_template_save),
                onClick = actions.onSave,
                isEnabled = !state.isSaving,
            )
        }
    }
}

@get:StringRes
private val SilenceTemplateState.nameProblem: Int?
    get() =
        when {
            TemplateProblem.NO_NAME in problems -> R.string.silences_template_no_name
            TemplateProblem.NAME_IN_USE in problems -> R.string.silences_template_name_in_use
            else -> null
        }

@get:StringRes
private val SilenceTemplateState.matcherProblem: Int?
    get() = R.string.silences_matches_everything.takeIf { TemplateProblem.MATCHES_EVERYTHING in problems }

@PreviewLightDark
@Composable
private fun SilenceTemplateScreenPreview() {
    val matcher = LabelMatcher(name = "instance", value = "web-1")
    val template =
        SilenceTemplate(name = "Reboot web-1", matchers = listOf(matcher), minutes = HALF_AN_HOUR, comment = "")
    DragonEyeTheme(isMotionRemoved = false) {
        SilenceTemplateScreen(
            state = SilenceTemplateState(template, isNew = true),
            actions = SilenceTemplateActions(),
            hasBackButton = true,
        )
    }
}
