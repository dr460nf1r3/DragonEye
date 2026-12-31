package org.dr460nf1r3.dragoneye.feature.assistant.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import org.dr460nf1r3.dragoneye.core.assistant.connection.ConnectionId
import org.dr460nf1r3.dragoneye.core.ui.choice.CertificateSwitch
import org.dr460nf1r3.dragoneye.core.ui.choice.ListRow
import org.dr460nf1r3.dragoneye.core.ui.choice.SwitchRow
import org.dr460nf1r3.dragoneye.core.ui.input.InputAction
import org.dr460nf1r3.dragoneye.core.ui.input.InputField
import org.dr460nf1r3.dragoneye.core.ui.input.SecretField
import org.dr460nf1r3.dragoneye.core.ui.label.ActionChip
import org.dr460nf1r3.dragoneye.core.ui.layout.AdvancedSection
import org.dr460nf1r3.dragoneye.core.ui.layout.ConnectedChoice
import org.dr460nf1r3.dragoneye.core.ui.layout.Section
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.assistant.ModelName
import org.dr460nf1r3.dragoneye.feature.assistant.R
import org.dr460nf1r3.dragoneye.core.ui.R as Common

private val MODEL_KEYBOARD =
    KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false)
private val ADDRESS_KEYBOARD = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Uri)

@Composable
internal fun OfferedConnections(
    offered: StableList<ModelName>,
    onOffer: (ConnectionId) -> Unit,
) {
    Section(stringResource(R.string.assistant_offered), itemGap = ListItemDefaults.SegmentedGap) {
        offered.forEachIndexed { index, model ->
            ListRow(
                onClick = { onOffer(model.id) },
                shapes = ListItemDefaults.segmentedShapes(index = index, count = offered.size),
                supportingContent = { Text(stringResource(R.string.assistant_use, model.server)) },
            ) { Text(model.model) }
        }
    }
}

@Composable
internal fun FormatChoice(
    state: ConnectState.Editing,
    onChange: (ConnectionForm) -> Unit,
) {
    Section(stringResource(R.string.assistant_format)) {
        ConnectedChoice(
            options = FormFormat.entries,
            chosen = state.form.format,
            onChoose = { onChange(state.form.withFormat(it)) },
            isFilled = true,
            label = { format ->
                stringResource(
                    if (format == FormFormat.ANTHROPIC) R.string.assistant_anthropic else R.string.assistant_openai,
                )
            },
        )
        Text(
            text = stringResource(R.string.assistant_format_hint),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

/** The app has no address of its own, so the one of the provider is only a proposal. */
@Composable
internal fun AddressField(
    state: ConnectState.Editing,
    onChange: (ConnectionForm) -> Unit,
) {
    val form = state.form
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap)) {
        InputField(
            value = form.address,
            onValueChange = { onChange(form.copy(address = it)) },
            label = stringResource(R.string.assistant_address),
            hint = stringResource(R.string.assistant_address_hint),
            problem = state.addressProblem?.let { stringResource(it.text) },
            keyboardOptions = ADDRESS_KEYBOARD,
        )
        if (form.address.isBlank()) {
            ActionChip(text = form.format.address, onClick = { onChange(form.copy(address = form.format.address)) })
        }
    }
}

private val AddressProblem.text: Int
    get() =
        when (this) {
            AddressProblem.MISSING -> R.string.assistant_address_missing
            AddressProblem.NOT_HTTPS -> R.string.assistant_address_not_https
            AddressProblem.NOT_AN_ADDRESS -> R.string.assistant_address_invalid
        }

@Composable
internal fun KeyField(
    state: ConnectState.Editing,
    key: TextFieldState,
) {
    SecretField(
        state = key,
        label = stringResource(R.string.assistant_key),
        isEnabled = state.step == null,
        onDone = {},
        hint = stringResource(if (state.hasStoredKey) R.string.assistant_key_stored else R.string.assistant_key_hint),
    )
}

@Composable
internal fun ModelField(
    state: ConnectState.Editing,
    actions: ConnectActions,
) {
    InputField(
        value = state.form.model,
        onValueChange = { actions.onChange(state.form.copy(model = it)) },
        label = stringResource(R.string.assistant_model),
        hint = stringResource(R.string.assistant_model_hint),
        problem = if (state.isModelMissing) stringResource(R.string.assistant_model_missing) else null,
        action =
            InputAction(
                icon = Common.drawable.ui_expand,
                description = stringResource(R.string.assistant_models_show),
                onClick = actions.onOpenModels,
            ),
        keyboardOptions = MODEL_KEYBOARD,
    )
}

@Composable
internal fun MoreFields(
    state: ConnectState.Editing,
    onChange: (ConnectionForm) -> Unit,
) {
    val form = state.form
    AdvancedSection(gap = MaterialTheme.spacing.cardGap) {
        SwitchRow(
            name = stringResource(R.string.assistant_bearer),
            hint = stringResource(R.string.assistant_bearer_hint),
            isOn = form.isBearer,
            onChange = { onChange(form.copy(isBearer = it)) },
        )
        CertificateSwitch(
            isTrusted = form.areUserCertificatesTrusted,
            onChange = { onChange(form.copy(areUserCertificatesTrusted = it)) },
            warning = stringResource(R.string.assistant_certificates_warning),
        )
    }
}
