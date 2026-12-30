package org.dr460nf1r3.dragoneye.feature.settings.backup

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalAutofillManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.button.SecondButton
import org.dr460nf1r3.dragoneye.core.ui.button.mainButtonSize
import org.dr460nf1r3.dragoneye.core.ui.choice.SwitchRow
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceForm
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.core.ui.state.ProblemText
import org.dr460nf1r3.dragoneye.feature.settings.R
import org.dr460nf1r3.dragoneye.feature.settings.login.SecretField

/** The [onCreate] gets null for a backup without a password. The user has confirmed this on a page of its own then. */
@Composable
internal fun CreateForm(
    form: CreatePage.Form,
    onCreate: (String?) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isEncrypted by rememberSaveable { mutableStateOf(true) }
    var isAsking by rememberSaveable { mutableStateOf(false) }
    val passwords = rememberPasswords()
    if (isAsking) {
        PlainQuestion(
            form = form,
            onCreate = { onCreate(null) },
            onProtect = {
                isEncrypted = true
                isAsking = false
            },
            onClose = onClose,
            modifier = modifier,
        )
    } else {
        ChoiceForm(
            title = stringResource(R.string.settings_backup_create),
            onClose = onClose,
            modifier = modifier,
            explanation = form.content(),
        ) {
            SwitchRow(
                name = stringResource(R.string.settings_backup_encrypt),
                hint = stringResource(R.string.settings_backup_encrypt_hint),
                isOn = isEncrypted,
                onChange = { isOn ->
                    isEncrypted = isOn
                    passwords.clear()
                },
                isEnabled = !form.isBusy,
            )
            if (isEncrypted) {
                PasswordPart(passwords, form, onCreate)
            } else {
                RiskCard()
                BackupButton(R.string.settings_backup_place, onClick = { isAsking = true }, isBusy = form.isBusy)
            }
        }
    }
}

@Composable
private fun ColumnScope.PasswordPart(
    passwords: Passwords,
    form: CreatePage.Form,
    onCreate: (String?) -> Unit,
) {
    var isChecked by remember { mutableStateOf(false) }
    val problem = if (isChecked) passwords.problem() else null
    val autofill = LocalAutofillManager.current
    val focus = LocalFocusManager.current
    val submit = {
        isChecked = true
        if (passwords.problem() == null) {
            autofill?.commit()
            focus.clearFocus()
            onCreate(passwords.first.text.toString())
        }
    }
    val newPassword = Modifier.semantics { contentType = ContentType.NewPassword }
    SecretField(
        state = passwords.first,
        label = stringResource(R.string.settings_password),
        isEnabled = !form.isBusy,
        onDone = { focus.moveFocus(FocusDirection.Down) },
        modifier = newPassword,
        problem = stringResource(R.string.settings_backup_password_missing).takeIf { problem == PasswordProblem.EMPTY },
    )
    SecretField(
        state = passwords.repeated,
        label = stringResource(R.string.settings_backup_repeat),
        isEnabled = !form.isBusy,
        onDone = submit,
        modifier = newPassword,
        problem = stringResource(R.string.settings_backup_different).takeIf { problem == PasswordProblem.DIFFERENT },
    )
    form.problem?.let { CreateProblemText(it) }
    BackupButton(R.string.settings_backup_place, onClick = submit, isBusy = form.isBusy)
}

@Composable
private fun PlainQuestion(
    form: CreatePage.Form,
    onCreate: () -> Unit,
    onProtect: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ChoiceForm(
        title = stringResource(R.string.settings_backup_question),
        onClose = onClose,
        modifier = modifier,
        explanation = stringResource(R.string.settings_backup_question_hint),
    ) {
        form.problem?.let { CreateProblemText(it) }
        BackupButton(R.string.settings_backup_protect, onProtect, isBusy = form.isBusy)
        if (!form.isBusy) {
            SecondButton(
                text = stringResource(R.string.settings_backup_unprotected),
                onClick = onCreate,
                modifier = Modifier.mainButtonSize(),
            )
        }
    }
}

@Composable
private fun RiskCard() {
    NoticeCard(
        severity = Severity.WARNING,
        title = stringResource(R.string.settings_backup_risk),
        explanation = stringResource(R.string.settings_backup_risk_hint),
    )
}

@Composable
private fun CreateProblemText(problem: CreateProblem) {
    val text =
        when (problem) {
            is CreateProblem.Locked -> problem.refusal.text()
            CreateProblem.NotCreated -> stringResource(R.string.settings_backup_not_created)
        }
    ProblemText(text)
}

@Composable
@ReadOnlyComposable
private fun CreatePage.Form.content(): String =
    if (profiles == 0) {
        stringResource(R.string.settings_backup_content_empty)
    } else {
        pluralStringResource(id = R.plurals.settings_backup_content, count = profiles, profiles)
    }
