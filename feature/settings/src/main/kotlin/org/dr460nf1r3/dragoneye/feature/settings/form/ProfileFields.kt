package org.dr460nf1r3.dragoneye.feature.settings.form

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import org.dr460nf1r3.dragoneye.core.ui.layout.Section
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.settings.R
import org.dr460nf1r3.dragoneye.feature.settings.overview.Choice
import org.dr460nf1r3.dragoneye.feature.settings.overview.Choices
import org.dr460nf1r3.dragoneye.feature.settings.overview.Options
import org.dr460nf1r3.dragoneye.feature.settings.overview.rowColors

private val NAME = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next)

@Composable
internal fun AddressFields(
    state: ProfileFormState.Editing,
    onChange: (ProfileForm) -> Unit,
    modifier: Modifier = Modifier,
) {
    val form = state.form
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.sectionGap), modifier = modifier) {
        FormTextField(
            value = form.name,
            onValueChange = { onChange(form.copy(name = it)) },
            label = R.string.settings_name,
            hint = R.string.settings_name_hint,
            problem = state.problems[FormField.NAME],
            keyboard = NAME,
        )
        Section(stringResource(R.string.settings_method), itemGap = MaterialTheme.spacing.partGap) {
            MethodChoice(chosen = form.method, onChoose = { onChange(form.copy(method = it)) })
            if (form.method == FormMethod.OIDC) {
                OidcFields(state, onChange = { onChange(form.copy(oidc = it)) })
            }
        }
        FormTextField(
            value = form.grafanaUrl,
            onValueChange = { onChange(form.copy(grafanaUrl = it)) },
            label = R.string.settings_grafana,
            hint = R.string.settings_grafana_hint,
            problem = state.problems[FormField.GRAFANA_URL],
            keyboard = ADDRESS,
        )
    }
}

@Composable
private fun MethodChoice(
    chosen: FormMethod,
    onChoose: (FormMethod) -> Unit,
) {
    Choices(
        options =
            Options(
                choices =
                    FormMethod.entries.map { method ->
                        Choice(
                            value = method,
                            name = stringResource(method.label),
                            explanation = stringResource(method.explanation),
                        )
                    },
                chosen = chosen,
            ),
        onChoose = onChoose,
    )
}

@get:StringRes
private val FormMethod.label: Int
    get() =
        when (this) {
            FormMethod.OIDC -> R.string.settings_method_oidc
            FormMethod.PASSWORD -> R.string.settings_method_password
            FormMethod.SERVICE_ACCOUNT -> R.string.settings_method_token
        }

@get:StringRes
private val FormMethod.explanation: Int
    get() =
        when (this) {
            FormMethod.OIDC -> R.string.settings_method_oidc_hint
            FormMethod.PASSWORD -> R.string.settings_method_password_hint
            FormMethod.SERVICE_ACCOUNT -> R.string.settings_method_token_hint
        }

/** The warning only appears with the switch, so it stays noticeable. */
@Composable
internal fun CertificateSwitch(
    isTrusted: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.cardGap), modifier = modifier) {
        SegmentedListItem(
            checked = isTrusted,
            onCheckedChange = onChange,
            shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
            colors = rowColors(),
            supportingContent = { Text(stringResource(R.string.settings_certificates_hint)) },
            trailingContent = { Switch(checked = isTrusted, onCheckedChange = null) },
        ) {
            Text(stringResource(R.string.settings_certificates))
        }
        if (isTrusted) {
            NoticeCard(
                severity = Severity.WARNING,
                title = stringResource(R.string.settings_certificates_warning),
                explanation = stringResource(R.string.settings_certificates_warning_text),
            )
        }
    }
}
