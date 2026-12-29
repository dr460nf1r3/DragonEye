package org.dr460nf1r3.dragoneye.feature.settings.form

import org.dr460nf1r3.dragoneye.core.model.BearerToken
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.RedirectUri
import org.junit.Assert.assertEquals
import org.junit.Test

class OidcFormTest {
    private val filled = OidcForm(issuer = "https://auth.example.org", clientId = "app")

    @Test
    fun `a form without changes gives the defaults of the contract`() {
        assertEquals(LoginMethod.Oidc(issuer = "https://auth.example.org", clientId = "app"), filled.toMethod())
    }

    @Test
    fun `a stored login comes back unchanged`() {
        val stored =
            LoginMethod.Oidc(
                issuer = "https://auth.example.org/realms/home",
                clientId = "app",
                scopes = listOf("openid", "roles"),
                parameters = mapOf("audience" to "grafana", "prompt" to "login"),
                bearer = BearerToken.ID,
                redirect = RedirectUri.DOUBLE_SLASH,
            )

        assertEquals(stored, stored.toForm().toMethod())
    }

    @Test
    fun `spaces, line breaks and empty rows do not matter`() {
        val form =
            filled.copy(
                scopes = " openid  profile\nopenid ",
                parameters = listOf(FormParameter(), FormParameter(name = " audience ", value = " grafana ")),
            )

        assertEquals(emptyMap<FormField, FormProblem>(), form.problems())
        assertEquals(listOf("openid", "profile"), form.toMethod().scopes)
        assertEquals(mapOf("audience" to "grafana"), form.toMethod().parameters)
    }

    @Test
    fun `scopes without openid are refused`() {
        val joined = filled.copy(scopes = "openid\u00a0profile")
        assertEquals(mapOf(FormField.SCOPES to FormProblem.NO_OPENID), joined.problems())
        assertEquals(mapOf(FormField.SCOPES to FormProblem.NO_OPENID), filled.copy(scopes = "profile").problems())
    }

    @Test
    fun `a parameter needs a name of its own`() {
        val audience = FormParameter(name = "audience", value = "grafana")
        mapOf(
            FormParameter(name = "", value = "grafana") to FormProblem.NO_NAME,
            FormParameter(name = "audience ", value = "other") to FormProblem.SAME_NAME,
        ).forEach { (parameter, problem) ->
            val form = filled.copy(parameters = listOf(audience, parameter))

            assertEquals(mapOf(FormField.PARAMETERS to problem), form.problems())
        }
    }
}
