package org.dr460nf1r3.dragoneye.feature.settings.form

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.BearerToken
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.RedirectUri

private const val OPENID = "openid"
private val SPACES = Regex("""[ \t\r\n]+""")

/** The scopes are one text with spaces, as the documentation of a provider shows them. */
@Serializable
data class OidcForm(
    val issuer: String = "",
    val clientId: String = "",
    val scopes: String = LoginMethod.Oidc.DEFAULT_SCOPES.joinToString(" "),
    val parameters: List<FormParameter> = emptyList(),
    val bearer: BearerToken = BearerToken.ACCESS,
    val redirect: RedirectUri = RedirectUri.SINGLE_SLASH,
)

internal fun LoginMethod.Oidc.toForm(): OidcForm =
    OidcForm(
        issuer = issuer,
        clientId = clientId,
        scopes = scopes.joinToString(" "),
        parameters = parameters.map { (name, value) -> FormParameter(name = name, value = value) },
        bearer = bearer,
        redirect = redirect,
    )

internal fun OidcForm.toMethod(): LoginMethod.Oidc =
    LoginMethod.Oidc(
        issuer = address(issuer),
        clientId = clientId.trim(),
        scopes = scopeList(),
        parameters = filledParameters().associate { it.name.trim() to it.value.trim() },
        bearer = bearer,
        redirect = redirect,
    )

internal fun OidcForm.problems(): Map<FormField, FormProblem> =
    listOfNotNull(
        problemOfAddress(issuer)?.let { FormField.ISSUER to it },
        problemOfText(clientId)?.let { FormField.CLIENT_ID to it },
        FormProblem.NO_OPENID.takeIf { OPENID !in scopeList() }?.let { FormField.SCOPES to it },
        problemOfParameters()?.let { FormField.PARAMETERS to it },
    ).toMap()

private fun OidcForm.scopeList(): List<String> = scopes.split(SPACES).filter { it.isNotEmpty() }.distinct()

// The user can leave a row empty.
private fun OidcForm.filledParameters(): List<FormParameter> =
    parameters.filter { it.name.isNotBlank() || it.value.isNotBlank() }

private fun OidcForm.problemOfParameters(): FormProblem? {
    val names = filledParameters().map { it.name.trim() }
    return when {
        "" in names -> FormProblem.NO_NAME
        names.distinct().size < names.size -> FormProblem.SAME_NAME
        else -> null
    }
}
