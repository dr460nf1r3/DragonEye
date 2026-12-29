package org.dr460nf1r3.dragoneye.feature.settings.form

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import org.dr460nf1r3.dragoneye.core.model.BearerToken
import org.dr460nf1r3.dragoneye.core.model.RedirectUri
import org.dr460nf1r3.dragoneye.core.ui.choice.Choice
import org.dr460nf1r3.dragoneye.core.ui.choice.Choices
import org.dr460nf1r3.dragoneye.core.ui.choice.Options
import org.dr460nf1r3.dragoneye.core.ui.layout.EdgeTextButton
import org.dr460nf1r3.dragoneye.core.ui.layout.Section
import org.dr460nf1r3.dragoneye.core.ui.layout.iconAtEnd
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.settings.R
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

@Composable
internal fun OidcFields(
    state: ProfileFormState.Editing,
    onChange: (OidcForm) -> Unit,
    modifier: Modifier = Modifier,
) {
    val form = state.form.oidc
    val problems = state.problems
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.partGap), modifier = modifier) {
        FormTextField(
            value = form.issuer,
            onValueChange = { onChange(form.copy(issuer = it)) },
            label = R.string.settings_issuer,
            hint = R.string.settings_issuer_hint,
            problem = problems[FormField.ISSUER],
            keyboard = ADDRESS,
        )
        FormTextField(
            value = form.clientId,
            onValueChange = { onChange(form.copy(clientId = it)) },
            label = R.string.settings_client_id,
            hint = R.string.settings_client_id_hint,
            problem = problems[FormField.CLIENT_ID],
            keyboard = IDENTIFIER,
        )
        AdvancedSection(hasProblem = FormField.SCOPES in problems || FormField.PARAMETERS in problems) {
            FormTextField(
                value = form.scopes,
                onValueChange = { onChange(form.copy(scopes = it)) },
                label = R.string.settings_scopes,
                hint = R.string.settings_scopes_hint,
                problem = problems[FormField.SCOPES],
                keyboard = IDENTIFIER,
            )
            RedirectChoice(form.redirect, onChoose = { onChange(form.copy(redirect = it)) })
            BearerChoice(form.bearer, onChoose = { onChange(form.copy(bearer = it)) })
            ParameterFields(
                form = form,
                problem = problems[FormField.PARAMETERS],
                onChange = { onChange(form.copy(parameters = it)) },
            )
        }
    }
}

// A problem inside keeps the section open, because the user must see it.
@Composable
private fun AdvancedSection(
    hasProblem: Boolean,
    content: @Composable () -> Unit,
) {
    var isOpened by rememberSaveable { mutableStateOf(false) }
    val isOpen = isOpened || hasProblem
    val state = stringResource(if (isOpen) R.string.settings_open else R.string.settings_closed)
    EdgeTextButton(
        onClick = { isOpened = !isOpen },
        modifier = Modifier.semantics { stateDescription = state },
    ) {
        Text(stringResource(R.string.settings_advanced))
        Icon(
            painterResource(if (isOpen) Icons.drawable.ui_collapse else Icons.drawable.ui_expand),
            contentDescription = null,
        )
    }
    AnimatedVisibility(visible = isOpen) {
        Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.sectionGap)) { content() }
    }
}

@Composable
private fun RedirectChoice(
    chosen: RedirectUri,
    onChoose: (RedirectUri) -> Unit,
) {
    val choices =
        RedirectUri.entries.map { Choice(it, name = it.address, explanation = stringResource(it.explanation)) }
    TitledChoices(R.string.settings_redirect, Options(choices, chosen), onChoose)
}

private val RedirectUri.explanation: Int
    @StringRes get() =
        when (this) {
            RedirectUri.SINGLE_SLASH -> R.string.settings_redirect_usual_hint
            RedirectUri.DOUBLE_SLASH -> R.string.settings_redirect_other_hint
        }

@Composable
private fun BearerChoice(
    chosen: BearerToken,
    onChoose: (BearerToken) -> Unit,
) {
    val choices =
        listOf(
            Choice(
                value = BearerToken.ACCESS,
                name = stringResource(R.string.settings_bearer_access),
                explanation = stringResource(R.string.settings_bearer_access_hint),
            ),
            Choice(
                value = BearerToken.ID,
                name = stringResource(R.string.settings_bearer_id),
                explanation = stringResource(R.string.settings_bearer_id_hint),
            ),
        )
    TitledChoices(R.string.settings_bearer, Options(choices, chosen), onChoose)
}

@Composable
private fun <T> TitledChoices(
    @StringRes title: Int,
    options: Options<T>,
    onChoose: (T) -> Unit,
) {
    Section(stringResource(title)) { Choices(options, onChoose) }
}

@Composable
private fun ParameterFields(
    form: OidcForm,
    problem: FormProblem?,
    onChange: (List<FormParameter>) -> Unit,
) {
    val parameters = form.parameters
    Section(stringResource(R.string.settings_parameters), itemGap = MaterialTheme.spacing.partGap) {
        Text(
            text = stringResource(problem?.message ?: R.string.settings_parameters_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = with(MaterialTheme.colorScheme) { if (problem == null) onSurfaceVariant else error },
        )
        parameters.forEachIndexed { index, parameter ->
            ParameterRow(
                parameter = parameter,
                onChange = { changed ->
                    onChange(parameters.mapIndexed { i, old -> if (i == index) changed else old })
                },
                onRemove = { onChange(parameters.filterIndexed { i, _ -> i != index }) },
            )
        }
        EdgeTextButton(onClick = { onChange(parameters + FormParameter()) }) {
            Text(stringResource(R.string.settings_add_parameter))
        }
    }
}

@Composable
private fun ParameterRow(
    parameter: FormParameter,
    onChange: (FormParameter) -> Unit,
    onRemove: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap),
    ) {
        FormTextField(
            value = parameter.name,
            onValueChange = { onChange(parameter.copy(name = it)) },
            label = R.string.settings_parameter_name,
            hint = null,
            problem = null,
            keyboard = IDENTIFIER,
            modifier = Modifier.weight(1f),
        )
        FormTextField(
            value = parameter.value,
            onValueChange = { onChange(parameter.copy(value = it)) },
            label = R.string.settings_parameter_value,
            hint = null,
            problem = null,
            keyboard = IDENTIFIER,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onRemove, modifier = Modifier.iconAtEnd()) {
            Icon(painterResource(Icons.drawable.ui_delete), stringResource(R.string.settings_remove_parameter))
        }
    }
}
